package com.sladamos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Every controller of a module serves under the module's address, such as {@code /api/books}. */
public record ApiPrefix(String prefix) {

    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    private static final String REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";

    public ArchRule rule() {
        return classes()
                .that()
                .areAnnotatedWith(REST_CONTROLLER)
                .should(new ArchCondition<JavaClass>("serve under " + prefix) {
                    @Override
                    public void check(JavaClass controller, ConditionEvents events) {
                        List<String> paths = pathsOf(controller);
                        if (paths.isEmpty()) {
                            String message = controller.getName() + " has no @RequestMapping with its address";
                            events.add(SimpleConditionEvent.violated(controller, message));
                        }
                        paths.stream()
                                .filter(path -> !isUnderPrefix(path))
                                .forEach(path -> events.add(SimpleConditionEvent.violated(
                                        controller, controller.getName() + " serves " + path)));
                    }
                })
                .allowEmptyShould(true);
    }

    private List<String> pathsOf(JavaClass controller) {
        Optional<JavaAnnotation<JavaClass>> mapping = controller.tryGetAnnotationOfType(REQUEST_MAPPING);
        return mapping.map(found -> Stream.concat(valuesOf(found, "path"), valuesOf(found, "value"))
                        .toList())
                .orElse(List.of());
    }

    private Stream<String> valuesOf(JavaAnnotation<JavaClass> mapping, String property) {
        Optional<Object> value = mapping.get(property);
        return value.map(String[].class::cast).stream().flatMap(Stream::of);
    }

    private boolean isUnderPrefix(String path) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }
}
