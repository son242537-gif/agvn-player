# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) after agvn_win32_screen.rb,
# before the game's scripts. The same as ../agvn_win32_text.rb, in the Ruby the old ones read (agvn_old.rb).
# MultiByteToWideChar and WideCharToMultiByte (kernel32): text between a code page and UTF-16, as Windows converts it.
# Code page 0 (the PC's own, CP_ACP) is a Japanese PC's, 932, as RPG Maker's games mostly were; 65001 is UTF-8. With no
# room given (0), each returns the size the text needs, in characters or bytes, as on Windows.
# Ruby 1.8 has no code pages: there only UTF-8 (65001) converts, and the others return 0, as with no stand-in.
module AgvnText
  class << self
    def encoding(cp)
      case cp.to_i
      when 0, 1, 2, 3, 932 then Encoding::Windows_31J
      when 65001 then Encoding::UTF_8
      else Encoding.find("CP#{cp.to_i}")
      end
    rescue ArgumentError
      Encoding::Windows_31J
    end

    # {count} units of {unit} bytes of {src}; up to and with the first 0 when {count} is negative
    def take(src, count, unit)
      bytes = src.is_a?(String) ? AgvnOld.bin(src) : ''
      return AgvnOld.bytes(bytes, 0, count.to_i * unit) || '' if count.to_i >= 0
      zero = "\0" * unit
      at = nil
      0.step(bytes.bytesize - 1, unit) do |i|
        if AgvnOld.bytes(bytes, i, unit) == zero
          at = i
          break
        end
      end
      at ? AgvnOld.bytes(bytes, 0, at + unit) : AgvnOld.join(bytes, zero)
    end

    # {out} into {buf} when it has {room} (in units of {unit}); the units written, or needed when {room} is 0
    def give(out, buf, room, unit)
      units = out.bytesize / unit
      return units if room.to_i <= 0
      return 0 if units > room.to_i || AgvnScreen.fill(buf, out) <= 0
      units
    end

    # Text of code page {cp} as UTF-16, low byte first; nil when this Ruby cannot convert it
    def wide(text, cp)
      if AgvnOld::ENCODINGS
        text = text.force_encoding(encoding(cp))
        return AgvnOld.bin(text.encode(Encoding::UTF_16LE, :invalid => :replace, :undef => :replace))
      end
      cp.to_i == 65001 ? text.unpack('U*').map { |c| c > 0xFFFF ? 0xFFFD : c }.pack('v*') : nil
    rescue StandardError
      nil
    end

    # UTF-16 text in code page {cp}; nil when this Ruby cannot convert it
    def narrow(text, cp)
      if AgvnOld::ENCODINGS
        text = text.force_encoding(Encoding::UTF_16LE)
        return AgvnOld.bin(text.encode(encoding(cp), :invalid => :replace, :undef => :replace, :replace => '?'))
      end
      cp.to_i == 65001 ? text.unpack('v*').pack('U*') : nil
    rescue StandardError
      nil
    end
  end
end

module Win32API_Impl
  module Kernel32
    # (code page, flags, text, its bytes, UTF-16 buffer, its room in characters)
    class MultiByteToWideChar
      def call(args)
        out = AgvnText.wide(AgvnText.take(args[2], args[3], 1), args[0])
        out ? AgvnText.give(out, args[4], args[5], 2) : 0
      end
    end

    # (code page, flags, UTF-16 text, its characters, buffer, its room in bytes, default char, default used)
    class WideCharToMultiByte
      def call(args)
        out = AgvnText.narrow(AgvnText.take(args[2], args[3], 2), args[0])
        out ? AgvnText.give(out, args[4], args[5], 1) : 0
      end
    end
  end
end
