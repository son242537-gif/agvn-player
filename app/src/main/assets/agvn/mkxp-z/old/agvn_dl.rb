# -*- coding: utf-8 -*-
# AGVN Player (agvn.io) - MIT License (see LICENSE). Loaded by mkxp-z (Ruby 1.8.7 or 1.9.3) before the game's scripts.
# The same as ../agvn_dl.rb, in the Ruby the old ones read (agvn_old.rb).
# DL, Ruby's library for C memory, which RGSS3 (VX Ace) has and this Ruby is built without (it would load Windows
# DLLs, and none runs on the phone): DL.malloc, DL.free and DL::CPtr, as far as scripts use them to hand Win32API a
# buffer by its address.
# The memory is a Ruby string. Its address is a number only Win32API's stand-ins know: agvn_win32.rb hands them the
# string. A byte reads as C's char, -128 to 127, as DL read it.
unless defined?(DL)
  module DL
    # Far from the numbers scripts pass otherwise: handles, key codes, sizes
    BASE = 0x7AC00000
    @memory = {}
    @next = BASE

    class DLError < StandardError; end

    class << self
      # No C library opens on the phone: as DL says of one it cannot open (agvn_dl_cfunc.rb gives a handle instead)
      def dlopen(lib, *_flags)
        raise DLError, "can't load #{lib}"
      end

      def malloc(size)
        size = [size.to_i, 0].max
        addr = @next
        @next += (size + 16) & ~15
        @memory[addr] = AgvnOld.bin("\0" * size)
        addr
      end

      def free(addr)
        @memory.delete(addr.to_i)
        nil
      end

      # The memory at {addr}: one DL.malloc gave, or nil
      def agvn_memory(addr)
        @memory[addr]
      end

    end

    class CPtr
      attr_reader :size

      def self.malloc(size, _free = nil)
        new(DL.malloc(size), size)
      end

      def initialize(addr, size = 0, _free = nil)
        @addr = addr.to_i
        @size = size.to_i
        @memory = DL.agvn_memory(@addr) || AgvnOld.bin("\0" * [@size, 0].max)
      end

      def to_i
        @addr
      end

      def null?
        @addr == 0
      end

      def agvn_memory
        @memory
      end

      def [](offset, len = nil)
        return AgvnOld.bytes(@memory, offset, len) if len
        b = AgvnOld.byte(@memory, offset) || 0
        b > 127 ? b - 256 : b
      end

      def []=(offset, *rest)
        if rest.size == 1
          bytes = [rest[0].to_i & 0xFF].pack('C')
        else
          bytes = AgvnOld.bytes(AgvnOld.bin(rest[1]), 0, rest[0].to_i)
        end
        bytes.bytesize.times do |i|
          AgvnOld.set_byte(@memory, offset + i, AgvnOld.byte(bytes, i)) if offset + i < @memory.bytesize
        end
        rest.last
      end

      # The bytes up to the first 0, or {len} of them
      def to_s(len = nil)
        len ? AgvnOld.bytes(@memory, 0, len) : AgvnOld.bin(@memory)[/\A[^\0]*/n]
      end

      def to_str(len = nil)
        AgvnOld.bytes(@memory, 0, len || @memory.bytesize)
      end

      def ==(other)
        other.is_a?(CPtr) && other.to_i == @addr
      end
      alias eql? ==

      def hash
        @addr.hash
      end
    end

    NULL = CPtr.new(0)
  end
end
