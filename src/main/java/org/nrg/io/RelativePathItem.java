/*
 * SessionBuilders: org.nrg.io.RelativePathItem
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.io;

public interface RelativePathItem {
  /**
   * Gets the path of this item relative to a root directory.
   * @return the relative path as a string
   */
  public String getRelativePath();
}
