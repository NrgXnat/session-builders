/**
 * Copyright (c) 2008,2009 Washington University
 */
package org.nrg.io;

import java.io.File;
import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public interface RelativePathWriterFactory {
  /**
   * Creates a RelativePathWriter
   * @param relativeDir Directory that will contain the output file; this path is
   *    relative to some root directory that the implementation class knows about.
   * @param nameargs arguments used to build the output filename
   * @return a RelativePathWriter for the specified file
   * @throws IOException
   */
  public RelativePathWriter getWriter(File relativeDir, Object...nameargs) throws IOException;
  public RelativePathWriter getWriter(Object...nameargs) throws IOException;
}
