/**
 * Copyright (c) 2006-2008 Washington University
 * 
 */
package org.nrg.session;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;

import java.text.SimpleDateFormat;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.Callable;

import org.apache.log4j.Logger;

import org.nrg.CausedIOException;
import org.nrg.attr.AttrAdapter;
import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrDef;
import org.nrg.attr.ExtAttrException;
import org.nrg.attr.ExtAttrValue;

import org.nrg.xdat.bean.XnatImagesessiondataBean;
import org.nrg.xdat.bean.base.BaseElement;
import org.nrg.xdat.bean.base.BaseElement.FormatException;
import org.nrg.xdat.bean.base.BaseElement.UnknownFieldException;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public abstract class SessionBuilder implements Runnable,Callable<XnatImagesessiondataBean> {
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
    public MultipleSessionException(final String...ids) {
      super("Multiple sessions found: " + Arrays.toString(ids));
      this.ids = ids;
    }
    public String[] getIDs() { return ids; }
  }

  protected final static class MultipleProjectIDsException extends Exception {
    private final static long serialVersionUID = 1L;
    private final String project;
    private final String[] ids;
    public MultipleProjectIDsException(final String project, final String...ids) {
      super("Multiple IDs specified for project " + project + ": " + Arrays.toString(ids));
      this.project = project;
      this.ids = ids;
    }
    public String getProject() { return project; }
    public String[] getIDs() { return ids; }
  }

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
    final Logger logger = Logger.getLogger(SessionBuilder.class);

    final StringBuilder path = new StringBuilder(root.getPath());
    removeTrailingChars(path, File.separatorChar);
    path.append(suffix);

    final FileOutputStream fos = new FileOutputStream(path.toString());
    fos.getChannel().lock();
    logger.debug("locked " + path);
    return new BufferedWriter(new OutputStreamWriter(fos));
  }

  private final static void removeTrailingChars(final StringBuilder sb, final char c) {
    for (int i = sb.length() - 1; i > 0 && c == sb.charAt(i); i--) {
      sb.deleteCharAt(i);
    }
  }

  
  protected final static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
      final Map<ExtAttrDef<S,V>,Exception> failures)
      throws IOException {
    try {
      return adapter.getValues(failures);
    } catch (ExtAttrException e) {
      if (e.getCause() instanceof IOException) {
        throw (IOException)e.getCause();
      } else {
        throw new CausedIOException(e.getCause());
      }
    }
  }
  
  protected final static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
      final Map<S,V> given, final Map<ExtAttrDef<S,V>,Exception> failures)
      throws IOException {
    try {
      return adapter.getValuesGiven(given, failures);
    } catch (ExtAttrException e) {
      if (e.getCause() instanceof IOException) {
        throw (IOException)e.getCause();
      } else {
        throw new CausedIOException(e.getCause());
      }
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
        if (null != val.getText()) {
          try {
            data.setDataField(name, val.getText());
          } catch (FormatException e) {
            logger.error("Bad content for " + name + ": " + val.getText(), e);
          } catch (UnknownFieldException e) {
            logger.error("Unknown field", e);
            throw new IllegalArgumentException(e);
          }
        }
        for (final Map.Entry<String,String> me : val.getAttrs().entrySet()) {
          try {
            data.setDataField(name + "/" + me.getKey(), me.getValue());
          } catch (FormatException e) {
            logger.error("Bad attribute value for " + name
                + " attribute " + me.getKey()
                + " [" + me.getValue() + "]", e);
          } catch (UnknownFieldException e) {
            logger.error("Unknown field", e);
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
   * @param writer the Writer to which output should be sent
   */
  public final XnatImagesessiondataBean writeSession(final Writer writer)
  throws IOException,MultipleSessionException {
    XnatImagesessiondataBean session;
    try {
      session = call();
    } catch (IOException e) {
      throw e;
    } catch (MultipleSessionException e) {
      throw e;
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    if (null == session) {
      throw new MultipleSessionException();
    }
    session.toXML(writer, true);
    writer.close();
    return session;
  }


  /* (non-Javadoc)
   * @see java.lang.Runnable#run()
   */
  public final void run() {
    try {
      writeSession(writer);
      logger.info("Wrote session XML for " + desc + ": " + getSessionInfo());
    } catch (IOException e) {
      logger.error("Session " + desc + " document build failed", e);
    } catch (MultipleSessionException e) {
      logger.error(desc + " should contain exactly one session", e);
    } catch (Exception e) {
      logger.error("Unable to write session XML for " + desc, e);
    }
  }
}
