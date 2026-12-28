# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) after win32_wrap.rb, before
# the game's scripts. The same as ../agvn_win32.rb, in the Ruby the old ones read (agvn_old.rb):
# - "user32", "User32", "user32.dll" and "USER32.DLL" are one DLL, and "FindWindow" also finds "FindWindowA";
# - a function nothing stands in for returns 0 and goes once to tim-tep.txt (AGVN_RGSS_FILES_LOG) as
#   "Win32API giả: <dll>!<function>"; a stand-in that fails returns 0 as well, and says so on the same line. One the
#   script says returns a string ("P") returns an empty one;
# - a buffer a script made with DL (agvn_dl.rb) reaches the stand-ins as the string it is;
# - Call, call's other name, takes the stand-in too, and a Win32API the script froze calls as any other.
# Not here: a DLL of the game raising inside a rescue (../agvn_win32_rescue.rb reads Ruby 3's compiled code).
module AgvnWin32
  LOG_LINES = 40
  # What is known of a function once: its stand-in, and that mkxp-z cannot load it (a script asking every frame)
  KNOWN = 1024
  @logged = {}
  @impls = {}
  @no_native = {}

  class << self
    # The DLL's name as a Ruby constant: "System/KGL2.klib" -> "KGL2", "user32.dll" -> "User32", "3d-fx" -> "Dll_3d_fx"
    def const_name(dll)
      base = File.basename(AgvnOld.bin(dll).tr('\\', '/'))
      base = base.sub(/\..*\z/mn, '') unless base[0, 1] == '.'
      base = base.gsub(/[^A-Za-z0-9_]/n, '_')
      base = "Dll_#{base}" unless base =~ /\A[A-Za-z]/n
      base[0, 1].upcase + base[1..-1].to_s
    end

    def key(dll, func)
      AgvnOld.join(dll, '!', func)
    end

    # The class standing in for {func} of {dll} (win32_wrap.rb's or AGVN's), or nil
    def impl(dll, func)
      k = key(dll, func)
      return @impls[k] if @impls.key?(k)
      found = lookup(dll, func)
      @impls[k] = found if @impls.size < KNOWN
      found
    end

    def no_native?(dll, func)
      @no_native.key?(key(dll, func))
    end

    def no_native(dll, func)
      @no_native[key(dll, func)] = true if @no_native.size < KNOWN
    end

    # Once for each function that returned 0 for want of a stand-in, or because its stand-in failed ({error})
    def stood_in(dll, func, error = nil)
      k = key(dll, func)
      return if @logged.key?(k) || @logged.size >= LOG_LINES
      @logged[k] = true
      line = AgvnOld.join('Win32API giả: ', k)
      line = AgvnOld.join(line, ' (', error.class, ': ', error.message, ')') if error
      System.puts(line)
      file = ENV['AGVN_RGSS_FILES_LOG']
      File.open(file, 'ab') { |f| f.puts(line) } if file && !file.empty?
    rescue StandardError
      nil # never in the game's way
    end

    # What a stand-in writes into: the memory behind a DL pointer or its address (agvn_dl.rb), else the argument
    def memory(arg)
      return arg unless defined?(DL) && DL.respond_to?(:agvn_memory)
      return arg.agvn_memory if arg.respond_to?(:agvn_memory)
      arg.is_a?(Integer) ? DL.agvn_memory(arg) || arg : arg
    end

    private

    def lookup(dll, func)
      mod = find(Win32API_Impl, const_name(dll))
      return nil unless mod.is_a?(Module)
      f = AgvnOld.bin(func)
      [f, "#{f}A", f.chomp('A'), f.chomp('W')].each do |name|
        c = name.empty? ? nil : find(mod, name)
        return c if c.is_a?(Class)
      end
      nil
    rescue StandardError
      nil
    end

    # {mod}'s constant named {name} in any case, without taking {name} for a constant name
    def find(mod, name)
      c = mod.constants.find { |k| AgvnOld.same?(k, name) }
      c ? mod.const_get(c) : nil
    end
  end
end

class Win32API
  alias_method :agvn_win32_wrap_call, :call

  def initialize(dll, func, *args)
    @dll = dll
    @func = func
    @called = false
    @string = args[1].to_s =~ /\Ap/i # what the script says it returns
    unless System.is_windows? && NATIVE_ON_WINDOWS
      impl = AgvnWin32.impl(dll, func)
      begin
        @mkxp_wrap_impl = impl.new if impl
      rescue StandardError
        @mkxp_wrap_impl = nil
      end
      return if @mkxp_wrap_impl
    end
    @mkxp_native_available = false
    return if AgvnWin32.no_native?(dll, func)
    begin
      mkxp_native_initialize(dll, func, *args)
      @mkxp_native_available = true
    rescue StandardError
      AgvnWin32.no_native(dll, func) # a DLL only Windows has: call returns 0
    end
  end

  def call(*args)
    if @mkxp_wrap_impl
      begin
        r = @mkxp_wrap_impl.call(args.map { |a| AgvnWin32.memory(a) })
        return r if r.is_a?(Integer) || r.is_a?(String)
        return r ? 1 : 0 # what Windows returns is a number
      rescue StandardError => e
        AgvnWin32.stood_in(@dll, @func, e)
        return 0
      end
    end
    return agvn_win32_wrap_call(*args) if @mkxp_native_available
    # 0, as win32_wrap.rb's call, without its note on the object: a script may freeze it
    AgvnWin32.stood_in(@dll, @func)
    @string ? '' : 0
  end

  alias_method :Call, :call
end
