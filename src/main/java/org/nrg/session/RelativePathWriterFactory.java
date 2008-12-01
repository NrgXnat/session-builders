/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.session;

import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public interface RelativePathWriterFactory {
  public RelativePathWriter getWriter(String label) throws IOException;
}
