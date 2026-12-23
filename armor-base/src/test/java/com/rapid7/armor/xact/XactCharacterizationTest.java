package com.rapid7.armor.xact;

import com.rapid7.armor.entity.Row;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class XactCharacterizationTest {
  @Test
  public void armorXactParse() {
    ArmorXact x = new ArmorXact("t:b:5:true");
    assertEquals("t", x.getTarget());
    assertEquals("b", x.getBaseline());
    assertEquals(Long.valueOf(5), x.getTime());
    assertEquals("t:b:5:true", x.toString());
  }

  @Test
  public void armorXactInvalid() {
    assertThrows(IllegalArgumentException.class, () -> new ArmorXact("a:b:c"));
    assertThrows(NumberFormatException.class, () -> new ArmorXact("a:b:x:true"));
  }

  @Test
  public void armorXactFourArgConstructorDropsBaselineAuto() {
    // baselineAuto argument is never assigned.
    assertEquals("t:b:5:false", new ArmorXact("t", "b", 5L, true).toString());
  }

  @Test
  public void distXactRecordChain() {
    DistXactRecord first = new DistXactRecord(new ArmorXact("a", "b", 1L, false), null);
    assertEquals("a", first.getCurrent());
    assertEquals(Long.valueOf(1), first.getCurrentTime());
    assertNull(first.getPrevious());
    DistXactRecord second = new DistXactRecord(new ArmorXact("c", "a", 2L, false), first);
    assertEquals("c", second.getCurrent());
    assertEquals("a", second.getPrevious());
    // previousTime is copied from previous.previousTime, not previous.currentTime.
    assertNull(second.getPreviousTime());
    assertFalse(second.getAutoCurrent());
    second.setAutoCurrent(true);
    assertEquals(true, second.getAutoCurrent());
    assertEquals("CURRENT", DistXactRecord.CURRENT_MARKER);
  }

  @Test
  public void distXactRecordObjectConstructor() {
    DistXactRecord r = new DistXactRecord("c", "5", "p", 7);
    assertEquals("c", r.getCurrent());
    assertEquals(Long.valueOf(5), r.getCurrentTime());
    assertEquals("p", r.getPrevious());
    assertEquals(Long.valueOf(7), r.getPreviousTime());
    DistXactRecord n = new DistXactRecord("c", null, null, null);
    assertNull(n.getCurrentTime());
    assertNull(n.getPrevious());
    assertThrows(IllegalArgumentException.class, () -> new DistXactRecord("c", new Object(), null, null));
    assertThrows(IllegalArgumentException.class, () -> new DistXactRecord("c", 1, null, new Object()));
  }

  @Test
  public void generateNewTransaction() {
    DistXactRecord base = new DistXactRecord("cur", "1", null, null);
    ArmorXact x = DistXactRecord.generateNewTransaction("next", base);
    assertEquals("next", x.getTarget());
    assertEquals("cur", x.getBaseline());
  }

  @Test
  public void xactError() {
    XactError plain = new XactError("boom");
    assertEquals("boom", plain.getMessage());

    ArmorXact x = new ArmorXact("a", "a", 1L, false);
    DistXactRecord base = new DistXactRecord("a", "1", null, null);
    XactError e = new XactError(x, base);
    assertEquals("The baseline transaction a equals the targeted transaction a", e.getMessage());
    assertSame(x, e.getArmorXact());
    assertSame(base, e.getBaseline());
  }

  @Test
  public void rows() {
    Row r = Row.buildRow(1, "a");
    assertEquals(Arrays.<Object>asList(1, "a"), r.getColumns());
    assertEquals(new Row(1, "a"), r);
    assertEquals(new Row(1, "a").hashCode(), r.hashCode());
    List<Row> rows = Row.buildRows(2, 1, 2, 3, 4);
    assertEquals(2, rows.size());
    assertEquals(new Row(3, 4), rows.get(1));
    assertThrows(RuntimeException.class, () -> Row.buildRows(2, 1, 2, 3));
  }

  @Test
  public void rowsFromListsWrapEachListAsOneColumn() {
    List<Row> rows = Row.buildRows(Arrays.asList(Arrays.<Object>asList(1, 2)));
    assertEquals(1, rows.size());
    assertEquals(1, rows.get(0).getColumns().size());
  }
}
