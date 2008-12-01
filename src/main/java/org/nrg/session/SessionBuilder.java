/**
 * Copyright (c) 2006-2008 Washington University
 * 
 */
package org.nrg.session;

import java.io.File;
import java.io.FileWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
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
 */
public abstract class SessionBuilder implements Runnable {
  private static final SimpleDateFormat logDateFormat = new SimpleDateFormat();

  private final Writer writer;
  private final String desc;
  private final Logger logger;

  public SessionBuilder(final String desc, final Writer writer) {
    this.desc = desc;
    this.writer = writer;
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

  /**
   * Returns a locked Writer for a file with the given name root and suffix
   * @param root
   * @param suffix
   * @return
   * @throws IOException
   */
  public final static Writer getLockedWriter(final File root, final String suffix)
  throws IOException {
    final StringBuilder path = new StringBuilder(root.getPath());
    removeTrailingChars(path, File.separatorChar);
    path.append(suffix);
    final FileOutputStream fos = new FileOutputStream(path.toString());
    fos.getChannel().lock();
    return new FileWriter(fos.getFD());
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
   * @param log PrintWriter to which message should be written
   * @param text Message to write
   * @return true if text was written
   */
  protected final boolean writeLog(final PrintWriter log, final StringBuilder text) {
    if (text.length() > 0) {
      log.format("%s at %s\n", this.getClass().getName(), logDateFormat.format(Calendar.getInstance().getTime()));
      log.println(text);
      return true;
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

    logger.debug("constructed session " + session);
    session.toXML(writer, true);
    logger.info("Wrote session XML for " + desc + ": " + getSessionInfo() + " to " + writer);
  }


  /* (non-Javadoc)
   * @see java.lang.Runnable#run()
   */
  public void run() {
    try {
      writeSession(writer);
      writer.close();
    } catch (IOException e) {
      logger.error("Session " + desc + " document build failed", e);
    }
  }
}
