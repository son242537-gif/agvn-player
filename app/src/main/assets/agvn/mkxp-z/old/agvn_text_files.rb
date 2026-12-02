# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) before the game's scripts.
# The reading half of ../agvn_text_files.rb, for Ruby 1.9.
# A file a script opens to read as text ("r", the default, without "b") reads as on Windows, where RPG Maker games are
# made and played: each "\r\n" of the file reaches the script as "\n". Ruby reads text mode so on Windows, and gives
# the "\r" too on the phone; a script's own reader of a text file may not expect it.
# Ruby's own text mode ("rt") does it here: File.open, File.new, open, File.read, File.readlines and File.foreach. A
# lone "\r" becomes "\n" as well (Windows keeps it; text files hardly have one). Writing, reading and writing ("r+"),
# binary files ("rb", File.binread), a mode given as a number, and a call with its own binmode, textmode or newline
# option stay as they were.
# Ruby 1.8 has no such mode: there files read as before, with their "\r".
if AgvnOld::ENCODINGS
  module AgvnTextFiles
    # Options that set the mode, or the newlines, their own way: "t" would contradict them
    OWN_MODE = [:binmode, :textmode, :flags, :newline, :universal_newline, :crlf_newline, :cr_newline,
                :lf_newline].freeze

    class << self
      # {mode} with "t" when it reads only, as text; any other mode as it is
      def mode(mode)
        return 'rt' if mode.nil?
        return mode unless mode.is_a?(String)
        fmode, enc = mode.split(':', 2)
        return mode unless fmode == 'r'
        enc ? "rt:#{enc}" : 'rt'
      end

      # File.new's arguments with a text mode: the mode comes second, or among the options (a Hash at the end).
      # The same array when nothing changes.
      def open_args(args)
        opts = args.last.is_a?(Hash) ? args.last : nil
        plain = opts ? args[0...-1] : args
        return args unless plain[0].is_a?(String) || plain[0].respond_to?(:to_path)
        return args if opts && OWN_MODE.any? { |k| opts.key?(k) }
        if opts && opts.key?(:mode)
          m = mode(opts[:mode])
          return m.equal?(opts[:mode]) ? args : plain + [opts.merge(:mode => m)]
        end
        text = plain.size == 1 ? [plain[0], 'rt'] : [plain[0], mode(plain[1])] + plain.drop(2)
        return args if plain.size > 1 && text[1].equal?(plain[1])
        opts ? text + [opts] : text
      end

      # File.read's arguments with a text mode among the options; the same array when nothing changes
      def read_args(args)
        opts = args.last.is_a?(Hash) ? args.last : nil
        return args if opts && OWN_MODE.any? { |k| opts.key?(k) }
        m = mode(opts ? opts[:mode] : nil)
        return args if opts && m.equal?(opts[:mode])
        opts ? args[0...-1] + [opts.merge(:mode => m)] : args + [{ :mode => m }]
      end
    end
  end

  begin
    class File
      alias_method :agvn_text_initialize, :initialize

      # File.open, File.new and open come here before the file opens; File.open runs its block afterwards, elsewhere
      def initialize(*args, &block)
        text = AgvnTextFiles.open_args(args)
        return agvn_text_initialize(*args, &block) if text.equal?(args)
        begin
          agvn_text_initialize(*text, &block)
        rescue ArgumentError
          agvn_text_initialize(*args, &block) # the game's own arguments, and their own error if they have one
        end
      end
    end

    class << IO
      [:read, :readlines].each do |m|
        native = "agvn_text_#{m}".to_sym
        alias_method native, m
        define_method(m) do |*args|
          text = AgvnTextFiles.read_args(args)
          next send(native, *args) if text.equal?(args)
          begin
            send(native, *text)
          rescue ArgumentError
            send(native, *args)
          end
        end
      end

      alias_method :agvn_text_foreach, :foreach

      # No second try here: the game's block runs inside, and its own error must not run it again
      def foreach(*args, &block)
        agvn_text_foreach(*AgvnTextFiles.read_args(args), &block)
      end
    end
  rescue StandardError
    nil # a Ruby without them reads as before
  end
end
