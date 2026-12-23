package com.rapid7.armor.write.writers;

import java.io.Serial;

public class EntityIdTypeException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 8420276413243977637L;

  public EntityIdTypeException(String msg) {
    super(msg);
  }
}
