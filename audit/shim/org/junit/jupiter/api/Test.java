package org.junit.jupiter.api;

import java.lang.annotation.*;

/** Minimal stand-in for org.junit.jupiter.api.Test (real JUnit is not available offline). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Test {}
