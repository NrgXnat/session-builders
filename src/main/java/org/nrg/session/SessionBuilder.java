/**
 * $Id: SessionBuilder.java,v 1.16.2.5 2008/04/27 20:25:33 karchie Exp $
 * Copyright (c) 2006,2007 Washington University
 * 
 */
package org.nrg.session;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;

import java.text.SimpleDateFormat;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.log4j.Logger;

import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrValue;

import org.nrg.xdat.bean.XnatImagesessiondataBean;
import org.nrg.xdat.bean.base.BaseElement;
import org.nrg.xdat.bean.base.BaseElement.FormatException;
import org.nrg.xdat.bean.base.BaseElement.UnknownFieldException;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 * @version $Revision: 1.16.2.5 $
 */
public abstract class SessionBuilder implements Runnable {
  private static final SimpleDateFormat logDateFormat = new SimpleDateFormat();
  private static final String LINE_SEPARATOR = System.getProperty("line.separator");

  private final File outfile;
  private final String desc;
  private final Logger logger;

  public SessionBuilder(final String desc, final File outfile) {
    this.desc = desc;
    this.outfile = outfile;
    this.logger = Logger.getLogger(this.getClass());
  }

  protected final static class MultipleSessionException extends Exception {
    private final static long serialVersionUID = 1L;
    private final String[] ids;
    public MultipleSessionException(final String[] ids) {
      super("Multiple sessions found: " + Arrays.asList(ids));
      this.ids = ids;
    }
    public String[] getIDs() { return ids; }
  }

  protected final static class MultipleProjectIDsException extends Exception {
    private final static long serialVersionUID = 1L;
    private final String project;
    private final String[] ids;
    public MultipleProjectIDsException(final String project, final String...ids) {
      super("Multiple IDs specified for project " + project + ": " + Arrays.asList(ids));
      this.project = project;
      this.ids = ids;
    }
    public String getProject() { return project; }
    public String[] getIDs() { return ids; }
  }

  protected abstract XnatImagesessiondataBean build() throws IOException,MultipleSessionException;

  public abstract String getSessionInfo();
  
  public final static File suffixFile(final File root, final String suffix) {
    final StringBuilder path = new StringBuilder(root.getPath());
    removeTrailingChars(path, File.separatorChar);
    path.append(suffix);
    return new File(path.toString());
  }
  
  private final static void removeTrailingChars(final StringBuilder sb, final char c) {
    for (int i = sb.length() - 1; i > 0 && c == sb.charAt(i); i--) {
      sb.deleteCharAt(i);
    }
  }
  
  
  public final static Collection<ExtAttrValue> setValues(final BaseElement data,
      final Collection<ExtAttrValue> values, final String...skipa) {
    return setValues(data, values, null, skipa);
  }

  /**
   * Sets values in the given bean corresponding to the given external attribute values
   * @param data Bean in which values should be set
   * @param values External attribute values
   * @param builders Map of BeanBuilders to handle subbeans (null for no builders)
   * @param skipa Attributes to be skipped; these are usually handled explicitly by the caller
   * @return
   */
  public final static Collection<ExtAttrValue> setValues(final BaseElement data,
      final Collection<ExtAttrValue> values, final Map<String,BeanBuilder> builders, final String...skipa) {
    final Logger logger = Logger.getLogger(SessionBuilder.class);
    final Collection<ExtAttrValue> skipped = new LinkedList<ExtAttrValue>();
    final Set<String> skip = new HashSet<String>(Arrays.asList(skipa == null ? new String[0] : skipa));

    for (final ExtAttrValue val : values) {
      final String name = val.getName();
      if (skip.contains(name)) {
	skipped.add(val);
      } else if (null != builders && builders.containsKey(name)) {
	try {
	  for (final BaseElement bean : builders.get(name).buildBeans(val)) {
	    try {
	      data.setReferenceField(name, bean);
	    } catch (FormatException e) {
	      logger.error("Bad content for " + name + ": " + val, e);
	    } catch (UnknownFieldException e) {
	      logger.error("Unknown field", e);
	      throw new IllegalArgumentException(e);
	    }
	  }
	} catch (ConversionFailureException e) {
	  logger.error("Bad content for " + name + ": " + val, e);
	}
      } else {
	if (val.getText() != null)
	  try {
	    data.setDataField(name, StringEscapeUtils.escapeXml(val.getText()));
	  } catch (FormatException e) {
	    logger.error("Bad content for " + name + ": " + val.getText(), e);
	  } catch (UnknownFieldException e) {
	    logger.error("Unknown field", e);
	    throw new IllegalArgumentException(e);
	  }
	  for (final String attr : val.getAttrNames()) {
	    try {
	      data.setDataField(name + "/" + attr, StringEscapeUtils.escapeXml(val.getAttrValue(attr)));
	    } catch (FormatException e) {
	      logger.error("Bad attribute value for " + name + ": " + val.getText(), e);
	    } catch (UnknownFieldException e) {
	      logger.error("Unknown field", e);
	      throw new IllegalArgumentException(e);
	    }
	  }
      }
    }

    return skipped;
  }

  /**
   * Append messages to the indicated log file.
   * @param log File to which message should be written
   * @param text Message to write
   * @return true if text was written
   */
  protected final boolean writeLog(final File log, final StringBuilder text) {
    if (text.length() > 0) {
      FileOutputStream fos = null;
      Writer out = null;

      try {
	fos = new FileOutputStream(log, true);
	out = new BufferedWriter(new OutputStreamWriter(fos));
	out.write(this.getClass().getName() + " at " + logDateFormat.format(Calendar.getInstance().getTime()));
	out.write(LINE_SEPARATOR);
	out.write(text.toString());
	out.write(LINE_SEPARATOR);
	return true;
      } catch (IOException e) {
	logger.error("Unable to write log message to " + log, e);
	logger.error("Message: " + text);
      } finally {
	if (out != null) try { out.close(); } catch (IOException ignore) {}
	if (fos != null) try { fos.close(); } catch (IOException ignore) {}
      }
    }
    return false;
  }

  /**
   * Reads all the files in the study directory, extract the necessary
   * attributes, translate as needed, and write the session description.
   * Designed to be called by the run() method. Assumes that the stream has been
   * opened and any necessary locks acquired.
   * Also contact the XNAT instance, if one is provided, to get any applicable
   * attribute definitions from the project spec.
   * @param writer the Writer to which output should be sent
   */
  private void writeSession(final Writer writer) throws IOException {
    final XnatImagesessiondataBean session;
    try {
      session = build();
    } catch (MultipleSessionException e) {
      throw new IOException(desc + " contains multiple sessions: "
	  + Arrays.asList(e.getIDs()));
    }
    if (null == session)
      throw new IOException("No session found in " + desc);

    session.toXML(writer, true);
    logger.info("Wrote session XML for " + desc + ": " + getSessionInfo());
  }


  /* (non-Javadoc)
   * @see java.lang.Runnable#run()
   */
  public void run() {
    final FileOutputStream fos;
    try {
      fos = new FileOutputStream(outfile);
    } catch (FileNotFoundException e) {
      logger.error("Unable to open session file " + outfile, e);
      return;
    }
    try {
      try {
	fos.getChannel().lock();
      } catch (IOException e) {
	logger.error("Unable to acquire lock on session file " + outfile, e);
	return;
      }

      final Writer writer = new BufferedWriter(new OutputStreamWriter(fos));
      try {
	writeSession(writer);
      } catch (IOException e) {
	logger.error("Session " + outfile + " summary failed", e);
	outfile.delete();
      } finally {
	try { writer.close(); } catch (IOException ignore) {}
      }
    } finally {
      try { fos.close(); } catch (IOException ignore) {}	// releases lock
    }
  }
}
