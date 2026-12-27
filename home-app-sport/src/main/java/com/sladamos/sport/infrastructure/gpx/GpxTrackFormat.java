package com.sladamos.sport.infrastructure.gpx;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.trail.ImportedTrack;
import com.sladamos.sport.domain.trail.TrackImport;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

@Component
public class GpxTrackFormat implements TrackImport {

    private static final String UNREADABLE = "sport.validation.gpx";
    private static final String HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<gpx version=\"1.1\" creator=\"HomeApp\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n"
            + "<trk><trkseg>\n";
    private static final String FOOTER = "</trkseg></trk>\n</gpx>\n";

    @Override
    public ImportedTrack read(byte[] file) {
        Element root = rootOf(file);
        List<Element> trackPoints = elements(root, "trkpt");
        List<Element> pointElements = trackPoints.isEmpty() ? elements(root, "rtept") : trackPoints;
        List<TrackPoint> points = pointElements.stream().map(this::pointOf).toList();
        List<Instant> times = pointElements.stream()
                .flatMap(element -> timeOf(element).stream())
                .toList();
        Optional<LocalDate> day =
                times.stream().findFirst().map(time -> LocalDate.ofInstant(time, ZoneId.systemDefault()));
        Optional<Integer> duration = durationOf(times);
        return new ImportedTrack(new TrackLine(points), nameOf(root), day, duration);
    }

    public TrackLine line(byte[] file) {
        Element root = rootOf(file);
        List<TrackPoint> points =
                elements(root, "trkpt").stream().map(this::pointOf).toList();
        return new TrackLine(points);
    }

    public byte[] write(TrackLine line) {
        StringBuilder gpx = new StringBuilder(HEADER);
        line.points().forEach(point -> gpx.append(pointText(point)));
        gpx.append(FOOTER);
        return gpx.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String pointText(TrackPoint point) {
        String position =
                String.format(Locale.ROOT, "<trkpt lat=\"%.6f\" lon=\"%.6f\">", point.latitude(), point.longitude());
        String height = point.elevation()
                .map(elevation -> String.format(Locale.ROOT, "<ele>%.1f</ele>", elevation))
                .orElse("");
        return position + height + "</trkpt>\n";
    }

    private Element rootOf(byte[] file) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(file));
            Element root = document.getDocumentElement();
            if (!"gpx".equals(root.getLocalName())) {
                throw new InvalidSportValueException(UNREADABLE);
            }
            return root;
        } catch (ParserConfigurationException | SAXException | IOException exception) {
            throw new InvalidSportValueException(UNREADABLE);
        }
    }

    private List<Element> elements(Element parent, String name) {
        NodeList nodes = parent.getElementsByTagNameNS("*", name);
        List<Element> found = new ArrayList<>();
        for (int index = 0; index < nodes.getLength(); index++) {
            found.add((Element) nodes.item(index));
        }
        return found;
    }

    private Optional<Element> child(Element parent, String name) {
        NodeList nodes = parent.getChildNodes();
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (node.getNodeType() == Node.ELEMENT_NODE && name.equals(node.getLocalName())) {
                return Optional.of((Element) node);
            }
        }
        return Optional.empty();
    }

    private Optional<String> text(Element parent, String name) {
        return child(parent, name)
                .map(element -> element.getTextContent().strip())
                .filter(text -> !text.isEmpty());
    }

    private TrackPoint pointOf(Element element) {
        double latitude = number(element.getAttribute("lat"));
        double longitude = number(element.getAttribute("lon"));
        Optional<Double> elevation = text(element, "ele").map(this::number);
        return new TrackPoint(latitude, longitude, elevation);
    }

    private double number(String text) {
        try {
            return Double.parseDouble(text.strip());
        } catch (NumberFormatException exception) {
            throw new InvalidSportValueException(UNREADABLE);
        }
    }

    private Optional<Instant> timeOf(Element element) {
        Optional<String> text = text(element, "time");
        try {
            return text.map(Instant::parse);
        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }

    private Optional<Integer> durationOf(List<Instant> times) {
        if (times.size() < 2) {
            return Optional.empty();
        }
        Duration duration = Duration.between(times.getFirst(), times.getLast());
        long seconds = duration.toSeconds();
        return seconds > 0 ? Optional.of((int) seconds) : Optional.empty();
    }

    private Optional<String> nameOf(Element root) {
        Optional<String> metadataName = child(root, "metadata").flatMap(metadata -> text(metadata, "name"));
        Optional<String> trackName = child(root, "trk").flatMap(track -> text(track, "name"));
        Optional<String> routeName = child(root, "rte").flatMap(route -> text(route, "name"));
        return trackName.or(() -> metadataName).or(() -> routeName);
    }
}
