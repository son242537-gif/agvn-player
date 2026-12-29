# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) before the game's scripts.
# For Ruby 1.8: a "{" in a regular expression that repeats nothing, as in /{(\d+),(\d+)}/ or /(\w+) {/, is the
# character itself to RPG Maker XP and to Ruby 1.9. Ruby 1.8.7 refuses the whole script over it ("there's no previous
# pattern, to which '{' would define cardinality at 1"), and the game stopped as it opened (report of 16/12/2026).
# Such a brace becomes "[{]", which is that character, on the same line. Ruby itself says which one: a script that may
# have one is compiled here first, nothing of it runs, and only the pattern Ruby names is changed. A pattern made while
# the game runs (Regexp.new) is read the same way. One with "#{...}" in it is not: Ruby sees it when its line runs.
# Each script changed goes once to tim-tep.txt (AGVN_RGSS_FILES_LOG).
unless AgvnOld::ENCODINGS
  module AgvnRegexp
    # Where such a brace can be: where a pattern or a part of one begins, or at a pattern's end. No other script is
    # compiled twice.
    MAYBE = %r{(?:[/(|^$]|\(\?[:=!>]|%r.|\\[AbBGzZ])\{|\{[/)!]}n
    # A line of Ruby's error: the script's line, what is wrong, and the pattern
    REFUSED = %r{^agvn:(\d+): (invalid regular expression; .*?): /(.*)/$}n

    class << self
      # The patterns Ruby refuses in {source}, compiled and not run (Ruby 1.8's own test_system.rb does it so)
      def refusals(source)
        eval("BEGIN { return [] }\n" + source, nil, 'agvn', 0)
      rescue SyntaxError
        $!.message.scan(REFUSED)
      end

      # {pattern} with the brace that Ruby's {error} names read as a character; nil when it is about something else
      def mend(pattern, error)
        return nil unless error =~ /'\{' (?:would define cardinality at (\d+)|can't be last)/n
        at = $1 ? $1.to_i - 1 : pattern.length - 1
        pattern[at, 1] == '{' ? pattern[0, at] + '[{]' + pattern[at + 1..-1] : nil
      end

      # {source} with those braces as characters, and the numbers of the changed lines; nil when there are none
      def fix(source)
        return nil unless source =~ MAYBE
        lines, changed = source.split("\n", -1), []
        begin
          before = changed.size
          refusals(lines.join("\n")).each do |number, error, pattern|
            text, mended = lines[number.to_i - 1], mend(pattern, error)
            next unless text && mended
            changed << number.to_i if text.sub!(%r{(/|%r[^\w\s])#{Regexp.quote(pattern)}}n) { $1 + mended }
          end
        end while changed.size > before # Ruby names only the first such brace of a pattern
        changed.empty? ? nil : [lines.join("\n"), changed.uniq]
      end

      # Every script of the game: mkxp-z has them decoded in $RGSS_SCRIPTS ([id, name, packed, source]) by now
      def apply(scripts)
        return unless scripts.is_a?(Array)
        scripts.each_with_index do |script, n|
          next unless script.is_a?(Array) && script[3].is_a?(String)
          fixed, at = fix(script[3])
          next unless fixed
          script[3] = fixed
          log(AgvnOld.join('Ruby 1.8: dấu "{" trong biểu thức (script ', n, " '", script[1], "', dòng ", at.join(', '),
                           ') đọc như trên PC'))
        end
      rescue StandardError
        nil # never in the game's way
      end

      def log(line)
        file = ENV['AGVN_RGSS_FILES_LOG']
        File.open(file, 'ab') { |f| f.puts(line) } if file && !file.empty?
      rescue StandardError
        nil
      end
    end
  end

  class << Regexp
    alias_method :agvn_regexp_new, :new

    def new(pattern, *args)
      agvn_regexp_new(pattern, *args)
    rescue RegexpError
      mended = AgvnRegexp.mend(pattern, $!.message)
      raise unless mended
      new(mended, *args)
    end
    alias_method :compile, :new
  end

  AgvnRegexp.apply($RGSS_SCRIPTS)
end
