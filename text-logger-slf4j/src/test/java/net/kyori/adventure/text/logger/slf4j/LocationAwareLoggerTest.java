/*
 * This file is part of adventure, licensed under the MIT License.
 *
 * Copyright (c) 2017-2025 KyoriPowered
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package net.kyori.adventure.text.logger.slf4j;

import java.io.Serial;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.util.ComponentMessageThrowable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.spi.LocationAwareLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

final class LocationAwareLoggerTest {
  private static String plain(final Component component) {
    final StringBuilder builder = new StringBuilder();
    ComponentFlattener.basic().flatten(component, builder::append);
    return builder.toString();
  }

  @Test
  void testThrowableCandidateIsPassedToLocationAwareLogger() {
    final TestLogger backing = new TestLogger();
    final ComponentLogger logger = new WrappingComponentLoggerImpl(backing, Component::toString);
    final Throwable thrown = new IllegalStateException("kaboom");

    logger.error("Failed to load {} while applying {}", "the config", thrown);

    assertSame(thrown, backing.throwable);
    assertEquals(1, backing.arguments.length);
    assertEquals("the config", backing.arguments[0]);
  }

  @Test
  void testComponentArgumentsAreSerializedForLocationAwareLogger() {
    final TestLogger backing = new TestLogger();
    final ComponentLogger logger = new WrappingComponentLoggerImpl(backing, LocationAwareLoggerTest::plain);

    logger.info("Hello {}", Component.text("friend"));
    assertEquals(1, backing.arguments.length);
    assertEquals("friend", backing.arguments[0]);

    logger.info("Hello {} {} {}", Component.text("a"), Component.text("b"), Component.text("c"));
    assertEquals(3, backing.arguments.length);
    assertEquals("a", backing.arguments[0]);
    assertEquals("b", backing.arguments[1]);
    assertEquals("c", backing.arguments[2]);
  }

  @Test
  void testComponentArgumentsAreSerializedForPlainLogger() {
    final PlainTestLogger backing = new PlainTestLogger();
    final ComponentLogger logger = new WrappingComponentLoggerImpl(backing, LocationAwareLoggerTest::plain);

    logger.info("Hello {}", Component.text("friend"));
    assertEquals(1, backing.arguments.length);
    assertEquals("friend", backing.arguments[0]);

    logger.info("Hello {} {} {}", Component.text("a"), Component.text("b"), Component.text("c"));
    assertEquals(3, backing.arguments.length);
    assertEquals("a", backing.arguments[0]);
    assertEquals("b", backing.arguments[1]);
    assertEquals("c", backing.arguments[2]);
  }

  @Test
  void testTrailingComponentMessageThrowableIsUnpackedAndSerialized() {
    final TestLogger backing = new TestLogger();
    final ComponentLogger logger = new WrappingComponentLoggerImpl(backing, LocationAwareLoggerTest::plain);
    final Throwable thrown = new ComponentMessageException(Component.text("kaboom"));

    logger.error("Failed to load {}", "the config", thrown);

    assertEquals(1, backing.arguments.length);
    assertEquals("the config", backing.arguments[0]);
    assertNotSame(thrown, backing.throwable);
    assertInstanceOf(UnpackedComponentThrowable.class, backing.throwable);
    assertEquals("kaboom", backing.throwable.getMessage());
  }

  static final class ComponentMessageException extends RuntimeException implements ComponentMessageThrowable {
    @Serial private static final long serialVersionUID = 1L;
    private final Component componentMessage;

    ComponentMessageException(final Component componentMessage) {
      super("plain message");
      this.componentMessage = componentMessage;
    }

    @Override
    public @Nullable Component componentMessage() {
      return this.componentMessage;
    }
  }

  abstract static class BaseTestLogger extends LegacyAbstractLogger {
    @Serial private static final long serialVersionUID = 1L;

    @Nullable Throwable throwable;
    Object @Nullable [] arguments;

    BaseTestLogger() {
      this.name = "test";
    }

    @Override
    public boolean isTraceEnabled() {
      return true;
    }

    @Override
    public boolean isDebugEnabled() {
      return true;
    }

    @Override
    public boolean isInfoEnabled() {
      return true;
    }

    @Override
    public boolean isWarnEnabled() {
      return true;
    }

    @Override
    public boolean isErrorEnabled() {
      return true;
    }

    @Override
    protected String getFullyQualifiedCallerName() {
      return BaseTestLogger.class.getName();
    }

    @Override
    protected void handleNormalizedLoggingCall(final Level level, final @Nullable Marker marker, final String message, final @Nullable Object[] arguments, final @Nullable Throwable throwable) {
      this.arguments = arguments;
      this.throwable = throwable;
    }
  }

  static final class TestLogger extends BaseTestLogger implements LocationAwareLogger {
    @Override
    public void log(final @Nullable Marker marker, final String fqcn, final int level, final String message, final @Nullable Object[] argArray, final @Nullable Throwable t) {
      this.arguments = argArray;
      this.throwable = t;
    }
  }

  static final class PlainTestLogger extends BaseTestLogger {
  }
}
