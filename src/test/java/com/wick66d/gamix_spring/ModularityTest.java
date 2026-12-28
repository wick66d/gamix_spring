package com.wick66d.gamix_spring;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

public class ModularityTest {
    private final ApplicationModules modules = ApplicationModules.of(GamixSpringApplication.class);

    @Test
    void printsModules() {
        modules.forEach(System.out::println);
    }

    @Test
    void verifiesModuleBoundaries() {
        modules.verify();
    }

    @Test
    void writeDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
