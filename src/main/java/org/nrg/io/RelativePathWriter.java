/**
 * Copyright (c) 2008,2009 Washington University
 */
package org.nrg.io;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;


/**
 * Writer that carries a notion of a relative path
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class RelativePathWriter extends Writer implements RelativePathItem {
  private final Writer writer;
  private final String relativePath, fullPath;
  
  public RelativePathWriter(final File root, final File out) throws IOException {
    if (!out.getPath().startsWith(root.getPath())) {
      throw new IOException("cannot construct path for " + out + " relative to " + root);
    }
    
    final StringBuilder relativePath = new StringBuilder(out.getPath().substring(root.getPath().length()));
    while (File.separatorChar == relativePath.charAt(0)) {
      relativePath.deleteCharAt(0);
    }
    this.relativePath = relativePath.toString();
    
    this.fullPath = getFullPath(out);
    this.writer = new FileWriter(out);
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

  public String getFullPath() { return fullPath; }
  
  /* (non-Javadoc)
   * @see org.nrg.session.RelativePathItem#getRelativePath()
   */
  public String getRelativePath() { return relativePath; }
  
  
  private static String getFullPath(final File f) {
    try {
      return f.getCanonicalPath();
    } catch (IOException e) {
      return f.getAbsolutePath();
    }
  }
}
