# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) after agvn_win32_screen.rb
# (AgvnScreen), before the game's scripts. The same as ../agvn_win32_ini.rb, in the Ruby the old ones read.
# GetPrivateProfileString and GetPrivateProfileInt (kernel32) read a key of an .ini file as Windows does: the value,
# or the default the script gives when the file, its section or its key is missing. They returned 0 and left the
# buffer empty, so a script got "" where a PC gives the default.
# A name without a folder is in Windows' own folder on a PC, where a game's .ini never is: the default, as there.
# Writing a key (WritePrivateProfileString) is not done: the game's files stay as they are.
module AgvnIni
  BOM = AgvnOld.bin([0xEF, 0xBB, 0xBF].pack('C3')).freeze

  class << self
    # The value of {key} in [{section}] of the file {path} names, as bytes; nil when there is none
    def value(path, section, key)
      path = AgvnScreen.text(path)
      section = AgvnScreen.text(section)
      key = AgvnScreen.text(key)
      return nil unless path && section && key && path.tr('\\', '/').include?('/')
      inside = false
      lines(path.tr('\\', '/')).each do |line|
        if line[0, 1] == '['
          inside = AgvnOld.same?(line[1..-1].sub(/\].*\z/mn, '').strip, section)
          next
        end
        name, eq, val = line.partition('=')
        return unquote(val.strip) if inside && !eq.empty? && AgvnOld.same?(name.strip, key.strip)
      end
      nil
    rescue StandardError
      nil
    end

    private

    def lines(path)
      text = AgvnOld.bin(File.open(path, 'rb') { |f| f.read })
      text = text[BOM.bytesize..-1] if text[0, BOM.bytesize] == BOM
      text.split(/\r?\n|\r/n).map { |l| l.strip }.reject { |l| l.empty? || l[0, 1] == ';' }
    end

    # Windows drops the quotes around a value
    def unquote(val)
      val.bytesize >= 2 && ['"', "'"].include?(val[0, 1]) && val[-1, 1] == val[0, 1] ? val[1..-2] : val
    end
  end
end

module Win32API_Impl
  module Kernel32
    # (section, key, default, buffer, buffer size, file): the bytes copied, the buffer ending with a 0
    class GetPrivateProfileString
      def call(args)
        size = args[4].to_i
        buf = args[3]
        return 0 if size <= 0 || !buf.is_a?(String) || buf.empty?
        found = AgvnIni.value(args[5], args[0], args[1]) || AgvnScreen.text(args[2]) || ''
        n = [found.bytesize, size - 1, buf.bytesize - 1].min
        AgvnScreen.fill(buf, AgvnOld.join(AgvnOld.bytes(found, 0, n), "\0"))
        n
      end
    end

    # (section, key, default, file): the number the key starts with, 0 if none, the default when it is missing
    class GetPrivateProfileInt
      def call(args)
        found = AgvnIni.value(args[3], args[0], args[1])
        return args[2].to_i if found.nil?
        found.strip[/\A[-+]?\d+/n].to_i
      end
    end
  end
end
