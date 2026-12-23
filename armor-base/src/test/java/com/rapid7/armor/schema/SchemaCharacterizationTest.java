package com.rapid7.armor.schema;

import com.rapid7.armor.Constants;
import com.rapid7.armor.columnfile.ColumnFileSection;
import com.rapid7.armor.interval.Interval;
import com.rapid7.armor.shard.ColumnShardId;
import com.rapid7.armor.shard.ModShardStrategy;
import com.rapid7.armor.shard.ShardId;
import com.rapid7.armor.store.StoreConstants;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SchemaCharacterizationTest {
  @Test
  public void dataTypeCodesAndLengths() {
    assertEquals("I", DataType.INTEGER.getCode());
    assertEquals("DT", DataType.DATETIME.getCode());
    assertEquals(2, DataType.BOOLEAN.getByteLength());
    assertEquals(DataType.LONG, DataType.getDataType("L"));
    assertNull(DataType.getDataType("nope"));
    assertEquals(4, DataType.INTEGER.rowCount(16));
    assertEquals(24, DataType.DOUBLE.determineByteLength(3));
    assertEquals(3, DataType.DOUBLE.determineNumValues(24));
  }

  @Test
  public void inferDataType() {
    assertEquals(DataType.INTEGER, DataType.inferDataType(1));
    assertEquals(DataType.DOUBLE, DataType.inferDataType(1.0d));
    assertEquals(DataType.STRING, DataType.inferDataType("s"));
    assertEquals(DataType.FLOAT, DataType.inferDataType(1f));
    assertEquals(DataType.LONG, DataType.inferDataType(1L));
    assertEquals(DataType.BOOLEAN, DataType.inferDataType(true));
    assertEquals(DataType.DATETIME, DataType.inferDataType(new Date(0)));
    assertEquals(DataType.DATETIME, DataType.inferDataType(Instant.EPOCH));
    assertThrows(IllegalArgumentException.class, () -> DataType.inferDataType(new Object()));
  }

  @Test
  public void writeAndTraverseIntegers() {
    ByteBuffer buf = ByteBuffer.allocate(64);
    Set<Integer> nulls = new HashSet<>();
    int written = DataType.INTEGER.writeValuesToByteBuffer(buf, nulls, new Object[] {1, null, 3});
    assertEquals(12, written);
    assertEquals(12, buf.position());
    assertEquals(new HashSet<>(Arrays.asList(2)), nulls);
    List<Object> values = DataType.INTEGER.traverseByteBufferToList(buf, 12);
    assertEquals(Arrays.<Object>asList(1, 0, 3), values);
  }

  @Test
  public void writeStringNullsAreNotRecorded() {
    ByteBuffer buf = ByteBuffer.allocate(64);
    Set<Integer> nulls = new HashSet<>();
    DataType.STRING.writeValuesToByteBuffer(buf, nulls, new Object[] {5, null, 7});
    assertTrue(nulls.isEmpty());
    assertEquals(12, buf.position());
  }

  @Test
  public void writeBooleanReturnsTwoBytesPerValueButWritesOne() {
    ByteBuffer buf = ByteBuffer.allocate(16);
    int written = DataType.BOOLEAN.writeValuesToByteBuffer(buf, new HashSet<>(), new Object[] {(byte) 1, null});
    assertEquals(4, written);
    assertEquals(2, buf.position());
  }

  @Test
  public void traverseByteBufferSkipsNulls() {
    ByteBuffer buf = ByteBuffer.allocate(16);
    buf.putLong(10L).putLong(20L);
    org.roaringbitmap.RoaringBitmap nil = new org.roaringbitmap.RoaringBitmap();
    nil.add(1);
    StringBuilder sb = new StringBuilder();
    DataType.LONG.traverseByteBuffer(buf, nil, 16, (row, v) -> sb.append(row).append('=').append(v).append(';'));
    assertEquals("2=20;", sb.toString());
  }

  @Test
  public void columnIds() {
    ColumnId id = new ColumnId("name", DataType.STRING);
    assertEquals("name_S", id.fullName());
    assertEquals(DataType.STRING, id.dataType());
    assertEquals("-name_S", ColumnId.keyName(id, true));
    assertEquals("_name_S", ColumnId.keyName(id, false));
    assertEquals(new ColumnId("name", "S"), id);
    assertEquals(new ColumnId("name", "S").hashCode(), id.hashCode());
    assertNotEquals(new ColumnId("name", "I"), id);
    assertEquals("ColumnId{name='name', type='S'}", id.toString());
    assertEquals(id, new ColumnId(id));
    assertEquals("a_I", new ColumnId(Paths.get("dir", "a_I")).fullName());
    assertThrows(IllegalArgumentException.class, () -> new ColumnId("nounderscore"));
    // Unknown type code results in an NPE rather than a descriptive error.
    assertThrows(NullPointerException.class, () -> new ColumnId("a_ZZ"));
  }

  @Test
  public void diffTableNames() {
    ColumnId id = new ColumnId("Asset", "I");
    assertEquals("t_hourly_asset_plus", DiffTableName.generatePlusTableDiffName("t", Interval.HOURLY, id));
    assertEquals("t_daily_asset_minus", DiffTableName.generateMinusTableDiffName("t", Interval.DAILY, id));
  }

  @Test
  public void columnShardId() {
    ShardId shard = new ShardId("ten", "tbl", "hourly", "start", 3);
    ColumnShardId c = new ColumnShardId(shard, "col", DataType.INTEGER);
    assertEquals("ten", c.getTenant());
    assertEquals("tbl", c.getTable());
    assertEquals("hourly", c.getInterval());
    assertEquals("start", c.getIntervalStart());
    assertEquals(3, c.getShardNum());
    assertEquals("ten_tbl_hourly_start_3_col_INTEGER", c.alternateString());
    assertEquals("shard=" + shard + "column=col_INTEGER", c.toSimpleString());
    assertEquals("ColumnShardId{shardId=" + shard + ", columnId=" + c.getColumnId() + "}", c.toString());
    ColumnShardId copy = new ColumnShardId(c);
    assertEquals(c, copy);
    assertEquals(c.hashCode(), copy.hashCode());
    assertFalse(c.equals(null));
    assertFalse(c.equals("x"));
    copy.setColumnId(new ColumnId("other", "I"));
    assertNotEquals(c, copy);
  }

  @Test
  public void shardIdBasics() {
    ShardId s = new ShardId("ten", "tbl", "hourly", "2021-03-17T10:00:00Z", 2);
    assertEquals("ten_tbl_hourly_2021-03-17T10:00:00Z_2", s.simpleString());
    assertEquals("ten/tbl/hourly/2021-03-17T10:00:00Z/2", s.shardIdPath());
    assertEquals("ShardId{tenant='ten', table='tbl', interval=hourly', intervalStart=2021-03-17T10:00:00Z', shardNum=2}",
        s.toString());
    assertEquals(s, new ShardId(s));
    assertEquals(s.hashCode(), new ShardId(s).hashCode());
    ShardId prev = ShardId.buildShardId(s, -1);
    assertEquals("2021-03-17T09:00:00Z", prev.getIntervalStart());
    assertEquals("2021-03-17T10:00:00Z", s.getIntervalStart());
  }

  @Test
  public void shardIdFromPath() {
    ShardId s = new ShardId(Paths.get("ten", "tbl", "daily", "start", "5", "col_I"));
    assertEquals("ten", s.getTenant());
    assertEquals("tbl", s.getTable());
    assertEquals("daily", s.getInterval());
    assertEquals("start", s.getIntervalStart());
    assertEquals(5, s.getShardNum());
    ShardId parsed = ShardId.parse(Paths.get("base", "ten", "tbl", "daily", "start", "5", "col_I"), Paths.get("base"));
    assertEquals(s, parsed);
  }

  @Test
  public void modShardStrategy() {
    assertEquals(4, new ModShardStrategy(10).shardNum("abc"));
    assertEquals(0, new ModShardStrategy(1).shardNum("anything"));
  }

  @Test
  public void constants() {
    assertEquals(65, Constants.RECORD_SIZE_BYTES);
    assertEquals(20, Constants.BEGIN_DELETE_OFFSET);
    assertEquals(21, Constants.BEGIN_NULL_BYTE_LENGTH_OFFSET);
    assertEquals(25, Constants.BEGIN_REAL_LENGTH_OFFSET);
    assertEquals(29, Constants.BEGIN_INSTANCE_ID_LENGTH_OFFSET);
    assertEquals(Constants.ColumnFileFormatVersion.VERSION_2, Constants.DEFAULT_VERSION);
    assertEquals(1, Constants.ColumnFileFormatVersion.VERSION_1.getVal());
    assertEquals(2, Constants.ColumnFileFormatVersion.VERSION_2.getVal());
    assertEquals(1, Constants.VERSION);
    assertEquals((short) 0xA1EE, Constants.MAGIC_HEADER);
    assertEquals("__tenant_cache", StoreConstants.TENANT_CACHE_DIR);
    assertEquals("__", StoreConstants.TENANT_EXCLUDE_FILTER_PREFIX);
  }

  @Test
  public void columnFileSections() {
    assertEquals(ColumnFileSection.METADATA, ColumnFileSection.fromID(1));
    assertEquals(ColumnFileSection.ROWGROUP, ColumnFileSection.fromID(5));
    assertEquals(ColumnFileSection.HEADER, ColumnFileSection.fromID(-1));
    assertNull(ColumnFileSection.fromID(99));
    assertEquals(4, ColumnFileSection.ENTITY_INDEX.getSectionID());
  }
}
