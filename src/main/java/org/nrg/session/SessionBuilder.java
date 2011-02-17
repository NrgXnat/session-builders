/**
 * Copyright (c) 2006-2011 Washington University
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

import org.apache.commons.lang.StringEscapeUtils;
import org.nrg.CausedIOException;
import org.nrg.attr.AttrAdapter;
import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrDef;
import org.nrg.attr.ExtAttrException;
import org.nrg.attr.ExtAttrValue;

import org.nrg.xdat.bean.XnatImagesessiondataBean;
import org.nrg.xdat.bean.base.BaseElement;
import org.nrg.xdat.bean.base.BaseElement.UnknownFieldException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author Kevin A. Archie <karchie@wustl.edu>
 */
public abstract class SessionBuilder implements Runnable,Callable<XnatImagesessiondataBean> {
    private static final SimpleDateFormat logDateFormat = new SimpleDateFormat();

    private final Logger logger = LoggerFactory.getLogger(SessionBuilder.class);

    private final File sessionDir;
    private final File file;
    private final Writer writer;
    private final String desc;
    private boolean isInPrearc = true;

    protected SessionBuilder(final File sessionDir, final String desc, final Writer writer, final File file) {
        this.sessionDir = sessionDir;
        this.desc = desc;
        if (null == writer && null == file) {
            throw new IllegalArgumentException("Either writer or file must be non-null");
        }
        this.writer = writer;
        this.file = file;
    }

    protected SessionBuilder(final File sessionDir, final String desc, final Writer writer) {
        this(sessionDir, desc, writer, null);
    }

    protected SessionBuilder(final File sessionDir, final String desc, final File file) {
        this(sessionDir, desc, null, file);
    }

    public final static class NoUniqueSessionException extends Exception {
        private final static long serialVersionUID = 1L;
        private final String[] ids;
        public NoUniqueSessionException(final String...ids) {
            super(buildMessage(ids));
            this.ids = ids;
        }
        public String[] getIDs() { return ids; }

        private static String buildMessage(final String...ids) {
            if (ids.length > 0) {
                return "Multiple sessions found: " + Arrays.toString(ids);
            } else {
                return "No session found";
            }
        }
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

    public final SessionBuilder setIsInPrearchive(boolean isInPrearchive) {
        this.isInPrearc = isInPrearchive;
        return this;
    }

    public final XnatImagesessiondataBean setPrearchivePath(final XnatImagesessiondataBean session)
    throws IOException {
        if (isInPrearc) {
            session.setPrearchivepath(StringEscapeUtils.escapeXml(sessionDir.getCanonicalPath()));
        }
        return session;
    }

    public final boolean useRelativePaths() { return isInPrearc; }

    public final static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
            final Map<ExtAttrDef<S,V>,Exception> failures)
            throws IOException {
        try {
            return adapter.getValues(failures);
        } catch (ExtAttrException e) {
            if (e.getCause() instanceof IOException) {
                throw (IOException)e.getCause();
            } else {
                throw new CausedIOException(e);
            }
        }
    }

    public final static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
            final Map<S,V> given, final Map<ExtAttrDef<S,V>,Exception> failures)
            throws IOException {
        try {
            return adapter.getValuesGiven(given, failures);
        } catch (ExtAttrException e) {
            if (e.getCause() instanceof IOException) {
                throw (IOException)e.getCause();
            } else {
                throw new CausedIOException(e);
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
        final Logger logger = LoggerFactory.getLogger(SessionBuilder.class);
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
                        } catch (UnknownFieldException e) {
                            logger.error("Unknown field", e);
                        }
                    }
                } catch (ConversionFailureException e) {
                    logger.info("Bad content for " + name + ": " + val, e);
                }
            } else {
                if (null != val.getText()) {
                    try {
                        data.setDataField(name, val.getText());
                    } catch (UnknownFieldException e) {
                        logger.error("Unknown field", e);
                    } catch (IllegalArgumentException e) {
                        logger.info("bad value for " + name, e);
                    }
                }
                for (final Map.Entry<String,String> me : val.getAttrs().entrySet()) {
                    try {
                        data.setDataField(name + "/" + me.getKey(), me.getValue());
                    } catch (UnknownFieldException e) {
                        logger.error("Unknown field", e);
                    } catch (IllegalArgumentException e) {
                        logger.info("bad value for " + name + "/" + me.getKey(), e);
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
    private final XnatImagesessiondataBean writeSession(final Writer writer)
    throws IOException,NoUniqueSessionException {
        IOException ioexception = null;
        try {
            XnatImagesessiondataBean session = call();
            if (null == session) {
                throw new NoUniqueSessionException();
            }
            session.toXML(writer, true);
            return session;
        } catch (IOException e) {
            throw ioexception = e;
        } catch (NoUniqueSessionException e) {
            throw e;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            try {
                writer.close();
            } catch (IOException e) {
                throw null == ioexception ? e : ioexception;
            }
        }
    }


    /* (non-Javadoc)
     * @see java.lang.Runnable#run()
     */
    public final void run() {
        try {
            IOException ioexception = null;
            final Writer writer;
            if (null == this.writer) {
                file.getParentFile().mkdirs();
                final FileOutputStream fos = new FileOutputStream(file);
                try {
                    logger.trace("locking {}", file);
                    fos.getChannel().lock();
                    logger.debug("locked {}", file);
                } catch (IOException e) {
                    logger.warn("unable to obtain lock on " + file, e);
                }
                writer = new BufferedWriter(new OutputStreamWriter(fos));
            } else {
                writer = this.writer;
            }
            try {
                writeSession(writer);
                logger.info("Wrote session XML for {}: {}", desc, getSessionInfo());
            } catch (IOException e) {
                throw ioexception = e;
            } catch (NoUniqueSessionException e) {
                logger.error(desc + " must contain exactly one session", e);
            } catch (Exception e) {
                logger.error("Unable to write session XML for " + desc, e);
            } finally {
                if (null == this.writer) {
                    try {
                        writer.close();
                    } catch (IOException e) {
                        throw null == ioexception ? e : ioexception;
                    }
                }
            }
        } catch (IOException e) {
            logger.error(desc + " write failed", e);
        }
    }
}
