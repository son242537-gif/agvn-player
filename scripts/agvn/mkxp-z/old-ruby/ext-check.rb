# AGVN Player - run by build-old-ruby.sh, by the Android build of Ruby 1.8.7 or 1.9.3 under qemu: what ext.sh compiled
# into the library is there and gives the right answers. Written for Ruby 1.8: no syntax newer than that.
# Copyright (c) 2026 agvn.io - MIT License.
$failed = 0
def check(name, got, want)
  return if got == want
  $failed += 1
  puts "ext-check: #{name}: #{got.inspect}, want #{want.inspect}"
end

check("require 'zlib' finds it loaded", (require 'zlib'), false)
text = "AGVN Player " * 2000
packed = Zlib::Deflate.deflate(text)
check("deflate packs", packed.size < 200, true)
check("inflate gives the text back", Zlib::Inflate.inflate(packed), text)
check("crc32", Zlib.crc32("AGVN Player"), 0xdcb26455)
check("adler32", Zlib.adler32("AGVN Player"), 0x141903ba)

if RUBY_VERSION >= "1.9"
  utf8 = lambda { |bytes| bytes.pack("C*").force_encoding("UTF-8") }
  a = utf8.call([0xE3, 0x81, 0x82]) # hiragana a
  zhong = utf8.call([0xE4, 0xB8, 0xAD]) # the Chinese character "middle"
  han = utf8.call([0xED, 0x95, 0x9C]) # the Korean syllable "han"
  [[a, "Shift_JIS", [0x82, 0xA0]], [a, "Windows-31J", [0x82, 0xA0]], [a, "EUC-JP", [0xA4, 0xA2]],
   [a, "UTF-16LE", [0x42, 0x30]], [a, "ISO-2022-JP", [0x1B, 0x24, 0x42, 0x24, 0x22, 0x1B, 0x28, 0x42]],
   [zhong, "GBK", [0xD6, 0xD0]], [zhong, "Big5", [0xA4, 0xA4]], [zhong, "GB18030", [0xD6, 0xD0]],
   [han, "EUC-KR", [0xC7, 0xD1]], [han, "CP949", [0xC7, 0xD1]],
   [utf8.call([0xC3, 0xA9]), "ISO-8859-1", [0xE9]], [utf8.call([0xE2, 0x82, 0xAC]), "Windows-1252", [0x80]],
   [utf8.call([0xD0, 0xAF]), "Windows-1251", [0xDF]], [utf8.call([0xD0, 0xAF]), "KOI8-R", [0xF1]]
  ].each do |string, encoding, bytes|
    check("to #{encoding}", (string.encode(encoding).bytes.to_a rescue $!), bytes)
    back = (bytes.pack("C*").force_encoding(encoding).encode("UTF-8") rescue $!)
    check("from #{encoding}", back, string)
  end
  check("CP932 is Windows-31J", (Encoding.find("CP932") rescue $!), Encoding::Windows_31J)
  check("a Shift_JIS string knows its characters", [0x82, 0xA0, 0x82, 0xA2].pack("C*").force_encoding("SJIS").size, 2)
  check("all encodings are listed", Encoding.name_list.size > 150, true)
end

puts "ext-check: ok" if $failed == 0
exit($failed == 0 ? 0 : 1)
