# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded first by the mkxp-z built with Ruby 1.8.7 or 1.9.3
# (libmkxp-z-18.so, libmkxp-z-19.so; scripts/agvn/mkxp-z/old-ruby), before win32_wrap.rb and this folder's scripts.
# This folder does for the old Rubies what the scripts one folder up do for Ruby 3.1. Those are written in Ruby 3;
# these in the Ruby that 1.8.7 and 1.9.3 both read: no hash of the {a: 1} kind, no "&.", no method either lacks.
# What differs between the two is asked for here: in Ruby 1.8 a string is its bytes, in 1.9 it has an encoding.
module AgvnOld
  # Ruby 1.9: a string has an encoding
  ENCODINGS = defined?(Encoding) ? true : false

  class << self
    # A copy of {s} as plain bytes
    def bin(s)
      s = s.to_s.dup
      s.force_encoding('ASCII-8BIT') if ENCODINGS
      s
    end

    # The parts as bytes, one after another: text of any encoding joins without an error
    def join(*parts)
      parts.map { |p| bin(p) }.join
    end

    # Whether two names are the same but for the case of A-Z, as Windows compares a DLL's or a key's name
    def same?(a, b)
      bin(a).casecmp(bin(b)) == 0
    end

    # The byte at {i} as a number, or nil
    def byte(s, i)
      ENCODINGS ? s.getbyte(i) : s[i]
    end

    def set_byte(s, i, b)
      if ENCODINGS
        s.setbyte(i, b)
      else
        s[i] = b
      end
    end

    # {len} bytes of {s} from {from}
    def bytes(s, from, len)
      ENCODINGS ? s.byteslice(from, len) : s[from, len]
    end

    # Seconds, for measuring time between two calls
    def now
      Time.now.to_f
    end
  end
end

unless ''.respond_to?(:getbyte)
  # Ruby 1.8 has no getbyte and setbyte, which win32_wrap.rb (mkxp-z) fills a script's buffer with
  class String
    def getbyte(i)
      self[i]
    end

    def setbyte(i, b)
      self[i] = b
    end
  end
end
