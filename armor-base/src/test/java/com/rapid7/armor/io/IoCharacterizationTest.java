package com.rapid7.armor.io;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class IoCharacterizationTest {
  @Test
  public void pathBuilder() {
    assertEquals("a/b/c", PathBuilder.buildPath("a", "b", "c"));
    assertEquals("a", PathBuilder.buildPath("a"));
    // No parts: substring(0, -1) fails.
    assertThrows(StringIndexOutOfBoundsException.class, () -> PathBuilder.buildPath());
  }

  @Test
  public void readFully() throws Exception {
    byte[] buf = new byte[5];
    int n = IOTools.readFully(new ByteArrayInputStream(new byte[] {1, 2, 3}), buf, 1, 3);
    assertEquals(3, n);
    assertArrayEquals(new byte[] {0, 1, 2, 3, 0}, buf);
  }

  @Test
  public void readFullyErrors() {
    byte[] buf = new byte[4];
    assertThrows(IllegalArgumentException.class, () -> IOTools.readFully(new ByteArrayInputStream(buf), buf, -1, 1));
    assertThrows(IllegalArgumentException.class, () -> IOTools.readFully(new ByteArrayInputStream(buf), buf, 0, 5));
    assertThrows(IllegalArgumentException.class, () -> IOTools.readFully(new ByteArrayInputStream(buf), buf, 0, -1));
    assertThrows(EOFException.class, () -> IOTools.readFully(new ByteArrayInputStream(new byte[2]), buf, 0, 4));
  }

  @Test
  public void skipFully() throws Exception {
    ByteArrayInputStream in = new ByteArrayInputStream(new byte[] {1, 2, 3, 4});
    assertEquals(3L, IOTools.skipFully(in, 3L));
    assertEquals(4, in.read());
    assertEquals(0L, IOTools.skipFully(in, 0L));
    assertThrows(IllegalArgumentException.class, () -> IOTools.skipFully(in, -1L));
  }

  @Test
  public void copy() throws Exception {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    IOTools.copy(new ByteArrayInputStream(new byte[] {9, 8, 7}), out);
    assertArrayEquals(new byte[] {9, 8, 7}, out.toByteArray());
  }

  @Test
  public void bufferPool() {
    FixedCapacityByteBufferPool pool = new FixedCapacityByteBufferPool(8);
    assertEquals(0, pool.currentSize());
    ByteBuffer b = pool.get();
    assertEquals(8, b.capacity());
    b.putInt(1);
    pool.release(b);
    assertEquals(1, pool.currentSize());
    assertEquals(0, b.position());
    assertSame(b, pool.get());
    assertEquals(0, pool.currentSize());
  }

  @Test
  public void bufferPoolReleaseNullIsSwallowed() {
    FixedCapacityByteBufferPool pool = new FixedCapacityByteBufferPool(8);
    pool.release(null);
    assertEquals(0, pool.currentSize());
  }
}
