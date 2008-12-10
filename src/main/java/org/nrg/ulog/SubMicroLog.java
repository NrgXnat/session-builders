/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.ulog;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

/**
 * Subordinate ulog (useful for scans within a session)
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class SubMicroLog implements MicroLog {
  private final class Message {
    final String s;
    final Throwable t;

    Message(final String s, final Throwable t) { this.s = s; this.t = t; }

    Message(final String s) { this(s, null); }

    void logTo(final MicroLog log) throws IOException {
      if (null != log) {
        if (null == t) {
          log.log(s);
        } else {
          log.log(s, t);
        }
      }
    }
  }

  private final Collection<Message> messages = new ArrayList<Message>();
  private final MicroLog log;

  public SubMicroLog(final MicroLog log) {
    this.log = log;
  }

  /* (non-Javadoc)
   * @see org.nrg.ulog.MicroLog#close()
   */
  @Override
  public void close() throws IOException {
    for (final Iterator<Message> i = messages.iterator(); i.hasNext(); i.remove()) {
      i.next().logTo(log);
    }
  }

  /* (non-Javadoc)
   * @see org.nrg.ulog.MicroLog#hasMessages()
   */
  @Override
  public boolean hasMessages() {
    return !messages.isEmpty();
  }

  /* (non-Javadoc)
   * @see org.nrg.ulog.MicroLog#log(java.lang.String)
   */
  @Override
  public void log(final String s) { messages.add(new Message(s)); }

  /* (non-Javadoc)
   * @see org.nrg.ulog.MicroLog#log(java.lang.String, java.lang.Throwable)
   */
  @Override
  public void log(final String s, final Throwable t) {
    messages.add(new Message(s, t));
  }
}
