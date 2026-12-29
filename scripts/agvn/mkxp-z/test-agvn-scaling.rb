# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks app/src/main/assets/agvn/mkxp-z/agvn_scaling.rb (how the picture is enlarged, picked while a game runs) on a
# PC, with any Ruby:
#   ruby scripts/agvn/mkxp-z/test-agvn-scaling.rb
# Graphics here has mkxp-z's smooth_scaling, 1 as mkxp.json gives it. Written for Ruby 1.8: no syntax newer than that.
SCRIPT = File.expand_path('../../../app/src/main/assets/agvn/mkxp-z/agvn_scaling.rb', File.dirname(File.expand_path(__FILE__)))
PICKED = File.join(ENV['TMPDIR'] || '/tmp', "agvn-scaling-#{$$}")
ENV['AGVN_RGSS_SCALING_FILE'] = PICKED
$failures = 0

def check(what, got, want)
  puts "#{got == want ? 'ok  ' : 'FAIL'} #{what}#{got == want ? '' : ": #{got.inspect}, want #{want.inspect}"}"
  $failures += 1 unless got == want
end

module Graphics
  @smooth_scaling = 1
  @set = 0
  class << self
    attr_reader :smooth_scaling, :set

    def update(*args)
      [:drawn, args]
    end

    def smooth_scaling=(value)
      @set += 1
      @smooth_scaling = value
    end
  end
end

def pick(mode) # as the app does (AgvnRgssScaling.flag), then a fifth of a second of the game
  File.open(PICKED, 'wb') { |f| f.write("\0" * (mode + 1)) }
  12.times { Graphics.update }
end

load SCRIPT
begin
  60.times { Graphics.update }
  check 'nothing picked: the way of mkxp.json stays', [Graphics.smooth_scaling, Graphics.set], [1, 0]
  check 'update answers as before', Graphics.update(1), [:drawn, [1]]
  File.open(PICKED, 'wb') {}
  60.times { Graphics.update }
  check 'a file the app is still writing says nothing', Graphics.set, 0
  [2, 3, 4, 0, 1].each do |mode|
    pick(mode)
    check "way #{mode} shows within a fifth of a second", Graphics.smooth_scaling, mode
  end
  120.times { Graphics.update }
  check 'each is set once', Graphics.set, 5
  Graphics.smooth_scaling = 0 # a script of the game
  120.times { Graphics.update }
  check 'a way the game sets itself stays', Graphics.smooth_scaling, 0
  pick(3)
  check 'until the player picks again', Graphics.smooth_scaling, 3
ensure
  File.delete(PICKED) if File.exist?(PICKED)
end

old = Module.new # an engine without the setting: the script leaves it alone
def old.update; :own; end
Object.send(:remove_const, :Graphics)
Graphics = old
load SCRIPT
check 'an engine without it is left as it is', [Graphics.update, Graphics.respond_to?(:agvn_scaling_update)], [:own, false]

puts($failures == 0 ? 'all passed' : "#{$failures} failed")
exit($failures == 0 ? 0 : 1)
