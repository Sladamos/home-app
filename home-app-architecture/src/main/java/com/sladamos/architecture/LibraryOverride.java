package com.sladamos.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import java.util.stream.Stream;

/** A method that overrides one of a library, such as a servlet filter, must keep the library's arguments. */
public class LibraryOverride {

    private static final String HOME_APP = "com.sladamos.";

    public boolean isTrueFor(JavaMethod method) {
        JavaClass owner = method.getOwner();
        String[] parameterTypes =
                method.getRawParameterTypes().stream().map(JavaClass::getName).toArray(String[]::new);
        return Stream.concat(owner.getAllRawSuperclasses().stream(), owner.getAllRawInterfaces().stream())
                .filter(type -> !type.getName().startsWith(HOME_APP))
                .anyMatch(type ->
                        type.tryGetMethod(method.getName(), parameterTypes).isPresent());
    }
}
