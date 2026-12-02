# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) after agvn_dl.rb and
# agvn_win32.rb, before the game's scripts. The same as ../agvn_dl_cfunc.rb, in the Ruby the old ones read.
# The rest of DL a script calls a Windows function with: DL.dlopen and DL::Handle (a DLL), handle['Function'] (its
# address), DL::CFunc.new(address, DL::TYPE_LONG).call([...]) and DL::CPtr[string] (a C string's address).
# A function called so reaches the same stand-in Win32API.new gives (win32_wrap.rb, agvn_win32*.rb), with a DL buffer
# as the string it is; one without a stand-in returns 0 and goes once to tim-tep.txt, as there.
if defined?(DL) && DL.respond_to?(:agvn_memory)
  module DL
    TYPE_VOID, TYPE_VOIDP, TYPE_CHAR, TYPE_SHORT, TYPE_INT, TYPE_LONG, TYPE_LONG_LONG, TYPE_FLOAT, TYPE_DOUBLE =
      0, 1, 2, 3, 4, 5, 6, 7, 8
    SIZEOF_VOIDP = SIZEOF_INT = SIZEOF_LONG = SIZEOF_FLOAT = 4 # RGSS's Windows is 32-bit
    SIZEOF_CHAR, SIZEOF_SHORT, SIZEOF_LONG_LONG, SIZEOF_DOUBLE = 1, 2, 8, 8
    RTLD_LAZY, RTLD_NOW, RTLD_GLOBAL = 1, 2, 256
    # Function addresses, far from DL.malloc's memory and from the numbers scripts pass otherwise
    FUNCTIONS = 0x7E000000
    @functions = {}
    @addresses = {}

    class << self
      # A handle whose functions are the stand-ins
      def dlopen(lib, *_flags)
        Handle.new(lib)
      end

      # The address of {func} of {dll}, the same each time
      def agvn_address(dll, func)
        key = AgvnWin32.key(dll, func)
        unless @addresses.key?(key)
          addr = FUNCTIONS + 16 * @functions.size
          @functions[addr] = [dll.to_s, func.to_s]
          @addresses[key] = addr
        end
        @addresses[key]
      end

      # [dll, function] at {addr}, or nil
      def agvn_function(addr)
        @functions[addr.to_i]
      end
    end

    class Handle
      def initialize(lib = nil, *_flags)
        @lib = lib.to_s
      end

      def sym(name)
        DL.agvn_address(@lib, name)
      end
      alias [] sym

      def to_i
        DL.agvn_address(@lib, '')
      end

      def close
        0
      end
    end

    class CFunc
      attr_reader :ctype, :calltype, :name

      def initialize(addr, type = TYPE_VOID, name = nil, calltype = :cdecl)
        @addr = addr.to_i
        @ctype = type
        @calltype = calltype
        @dll, func = DL.agvn_function(@addr)
        @name = (name || func).to_s
      end

      def to_i
        @addr
      end
      alias ptr to_i

      # The stand-in's result, as Win32API's call gives it; 0 for none
      def call(args = [])
        if @stub.nil?
          c = AgvnWin32.impl(@dll, @name)
          @stub = c ? c.new : false
        end
        unless @stub
          AgvnWin32.stood_in(@dll, @name)
          return 0
        end
        r = @stub.call(Array(args).map { |a| AgvnWin32.memory(a) })
        return r if r.is_a?(Integer) || r.is_a?(Float)
        r ? 1 : 0
      rescue StandardError => e
        AgvnWin32.stood_in(@dll, @name, e)
        0
      end
      alias [] call
    end

    class CPtr
      # A C string's address: the bytes of {obj} and a 0, in memory a stand-in reads as the string; an address or
      # CPtr as it is
      def self.to_ptr(obj)
        return obj if obj.is_a?(CPtr)
        return new(obj.to_i) if obj.is_a?(Integer)
        bytes = AgvnOld.join(obj, "\0")
        addr = DL.malloc(bytes.bytesize)
        DL.agvn_memory(addr).replace(bytes)
        new(addr, bytes.bytesize)
      end

      class << self
        alias [] to_ptr
      end
    end
  end
end
