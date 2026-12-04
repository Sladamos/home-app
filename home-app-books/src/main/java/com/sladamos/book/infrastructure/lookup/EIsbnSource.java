package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundSeries;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

@Component
public class EIsbnSource implements BookDataSource {

    private static final Map<String, Binding> BINDINGS = Map.of("BB", Binding.HARDCOVER, "BC", Binding.PAPERBACK);

    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private static final String AUTHOR_ROLE = "A01";

    private static final String MAIN_TITLE = "01";

    private static final String PUBLICATION_DATE_ROLE = "01";

    private static final List<String> PAGE_EXTENTS = List.of("00", "11");

    private static final String DESCRIPTION_TYPE = "03";

    private static final String FRONT_COVER = "01";

    private static final int YEAR_LENGTH = 4;

    private static final int DATE_LENGTH = 8;

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final XmlDocuments xmlDocuments;

    private final PersonNames personNames;

    private final LanguageCodes languageCodes;

    private final TitleVolumes titleVolumes;

    public EIsbnSource(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            XmlDocuments xmlDocuments,
            PersonNames personNames,
            LanguageCodes languageCodes,
            TitleVolumes titleVolumes) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.xmlDocuments = xmlDocuments;
        this.personNames = personNames;
        this.languageCodes = languageCodes;
        this.titleVolumes = titleVolumes;
    }

    @Override
    public LookupSource source() {
        return LookupSource.E_ISBN;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        URI uri = URI.create(lookupProperties.eIsbnUrl() + "/IsbnWeb/api.xml?isbn=" + isbn.digits());
        Optional<String> body = lookupHttpClient.text(uri, "application/xml");
        return body.map(xmlDocuments::rootOf)
                .flatMap(root -> xmlDocuments.child(root, "Product"))
                .map(this::editionOf);
    }

    private FoundEdition editionOf(Element product) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        Optional<Element> detail = xmlDocuments.child(product, "DescriptiveDetail");
        detail.ifPresent(descriptive -> describe(descriptive, builder));
        xmlDocuments.child(product, "PublishingDetail").ifPresent(publishing -> publish(publishing, builder));
        descriptionOf(product).ifPresent(builder::description);
        coverLinkOf(product).ifPresent(builder::coverLink);
        return builder.build();
    }

    private void describe(Element detail, FoundEditionBuilder builder) {
        xmlDocuments.text(detail, "ProductForm").map(BINDINGS::get).ifPresent(builder::binding);
        xmlDocuments.children(detail, "TitleDetail").stream()
                .filter(title -> xmlDocuments
                        .text(title, "TitleType")
                        .filter(MAIN_TITLE::equals)
                        .isPresent())
                .flatMap(title -> xmlDocuments.path(title, "TitleElement").stream())
                .flatMap(element -> xmlDocuments.text(element, "TitleText").stream())
                .findFirst()
                .map(titleVolumes::split)
                .ifPresent(title -> title.describe(builder));
        xmlDocuments.children(detail, "Contributor").stream()
                .filter(contributor -> xmlDocuments
                        .text(contributor, "ContributorRole")
                        .filter(AUTHOR_ROLE::equals)
                        .isPresent())
                .flatMap(contributor -> nameOf(contributor).stream())
                .forEach(builder::author);
        xmlDocuments.children(detail, "Language").stream()
                .flatMap(language -> xmlDocuments.text(language, "LanguageCode").stream())
                .findFirst()
                .flatMap(languageCodes::twoLetterCodeOf)
                .ifPresent(builder::language);
        xmlDocuments.children(detail, "Extent").stream()
                .filter(extent -> xmlDocuments
                        .text(extent, "ExtentType")
                        .filter(PAGE_EXTENTS::contains)
                        .isPresent())
                .flatMap(extent -> xmlDocuments.text(extent, "ExtentValue").stream())
                .filter(pages -> pages.matches("\\d+"))
                .map(Integer::valueOf)
                .findFirst()
                .ifPresent(builder::pageCount);
        seriesOf(detail).ifPresent(builder::series);
    }

    private Optional<String> nameOf(Element contributor) {
        Optional<String> inverted =
                xmlDocuments.text(contributor, "PersonNameInverted").map(personNames::natural);
        return inverted.isPresent() ? inverted : xmlDocuments.text(contributor, "PersonName");
    }

    private Optional<FoundSeries> seriesOf(Element detail) {
        return xmlDocuments
                .path(detail, "Collection", "TitleDetail", "TitleElement")
                .flatMap(element -> xmlDocuments
                        .text(element, "TitleText")
                        .map(name -> new FoundSeries(
                                name,
                                xmlDocuments
                                        .text(element, "PartNumber")
                                        .filter(part -> part.matches("\\d+"))
                                        .map(Integer::valueOf)
                                        .orElse(null))));
    }

    private void publish(Element publishing, FoundEditionBuilder builder) {
        Optional<String> imprint =
                xmlDocuments.path(publishing, "Imprint").flatMap(element -> xmlDocuments.text(element, "ImprintName"));
        Optional<String> publisher = imprint.isPresent()
                ? imprint
                : xmlDocuments
                        .path(publishing, "Publisher")
                        .flatMap(element -> xmlDocuments.text(element, "PublisherName"));
        publisher.ifPresent(builder::publisher);
        xmlDocuments.children(publishing, "PublishingDate").stream()
                .filter(date -> xmlDocuments
                        .text(date, "PublishingDateRole")
                        .filter(PUBLICATION_DATE_ROLE::equals)
                        .isPresent())
                .flatMap(date -> xmlDocuments.text(date, "Date").stream())
                .findFirst()
                .ifPresent(date -> addDate(date, builder));
    }

    private void addDate(String date, FoundEditionBuilder builder) {
        if (date.length() >= YEAR_LENGTH && date.substring(0, YEAR_LENGTH).matches("\\d{4}")) {
            builder.publicationYear(Integer.valueOf(date.substring(0, YEAR_LENGTH)));
        }
        if (date.length() == DATE_LENGTH) {
            parsedDate(date).ifPresent(builder::publicationDate);
        }
    }

    private Optional<LocalDate> parsedDate(String date) {
        try {
            return Optional.of(LocalDate.parse(date, BASIC_DATE));
        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }

    private Optional<String> descriptionOf(Element product) {
        return xmlDocuments.child(product, "CollateralDetail").stream()
                .flatMap(collateral -> xmlDocuments.children(collateral, "TextContent").stream())
                .filter(content -> xmlDocuments
                        .text(content, "TextType")
                        .filter(DESCRIPTION_TYPE::equals)
                        .isPresent())
                .flatMap(content -> xmlDocuments.text(content, "Text").stream())
                .findFirst();
    }

    private Optional<String> coverLinkOf(Element product) {
        return xmlDocuments.child(product, "CollateralDetail").stream()
                .flatMap(collateral -> xmlDocuments.children(collateral, "SupportingResource").stream())
                .filter(resource -> xmlDocuments
                        .text(resource, "ResourceContentType")
                        .filter(FRONT_COVER::equals)
                        .isPresent())
                .flatMap(resource -> xmlDocuments.children(resource, "ResourceVersion").stream())
                .flatMap(version -> xmlDocuments.text(version, "ResourceLink").stream())
                .findFirst();
    }
}
