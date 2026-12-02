# Stress for the old Rubies built for Android: objects kept only through locals while many collections run, strings,
# hashes, deep recursion, exceptions, threads and Marshal (what RGSS scripts lean on).
def deep(n, acc)
  return acc.size if n == 0
  s = "v" + n.to_s
  x = [s, {n => s}, s * 3]
  GC.start if n % 97 == 0
  r = deep(n - 1, acc << x.last.size)
  raise "lost" unless s == "v" + n.to_s && x[1][n] == s
  r
end
total = 0
20.times do |round|
  keep = (1..5000).map { |i| ["k#{i}", i * round, {i => i.to_s}] }
  junk = (1..20000).map { |i| "junk#{i}" * 2 }
  junk = nil
  GC.start
  keep.each_with_index { |k, i| raise "bad #{i}" unless k[0] == "k#{i + 1}" && k[2][i + 1] == (i + 1).to_s }
  total += deep(600, [])
  begin
    raise ArgumentError, "x" * 100
  rescue ArgumentError => e
    total += e.message.size
  end
  data = Marshal.load(Marshal.dump(keep[0, 200]))
  raise "marshal" unless data[199][0] == "k200"
end
threads = (1..4).map do |t|
  Thread.new { s = 0; 2000.times { |i| s += [i, t].inspect.size; Thread.pass if i % 50 == 0 }; s }
end
total += threads.inject(0) { |a, t| a + t.value }
puts "stress ok #{total} on #{RUBY_VERSION} #{RUBY_PLATFORM}"
