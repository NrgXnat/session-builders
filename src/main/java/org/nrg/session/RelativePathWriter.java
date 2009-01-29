/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.session;

import java.io.File;
import java.io.IOException;
import java.io.Writer;

/**
 * Writer that carries a notion of a relative path
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class RelativePathWriter extends Writer implements RelativePathItem {
  private final Writer writer;
  private final File path;
  private final String rpath;
  
  public RelativePathWriter(final Writer writer, final File path, final String rpath) {
    this.writer = writer;
    this.path = path;
    this.rpath = rpath;
  }

  /* (non-Javadoc)
   * @see java.io.Writer#close()
   */
  @Override
  public void close() throws IOException {
    writer.close();
  }

  /* (non-Javadoc)
   * @see java.io.Writer#flush()
   */
  @Override
  public void flush() throws IOException {
    writer.flush();
  }

  /* (non-Javadoc)
   * @see java.io.Writer#write(char[], int, int)
   */
  @Override
  public void write(char[] cbuf, int off, int len) throws IOException {
    writer.write(cbuf, off, len);
  }

  public String getFullPath() {
    try {
      return path.getCanonicalPath();
    } catch (IOException e) {
      return path.getAbsolutePath();
    }
  }
  
  /* (non-Javadoc)
   * @see org.nrg.session.RelativePathItem#getRelativePath()
   */
  public String getRelativePath() {
    return rpath;
  }
}
