# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks app/src/main/assets/agvn/mkxp-z/agvn_env.rb (Windows' variables on a phone) on a PC, with any Ruby:
#   ruby scripts/agvn/mkxp-z/test-agvn-env.rb
# The Windows drive here is a new one, with the folders the app's container pattern has. Written for Ruby 1.8: no
# syntax newer than that.
HERE = File.dirname(File.expand_path(__FILE__))
SCRIPT = File.expand_path('../../../app/src/main/assets/agvn/mkxp-z/agvn_env.rb', HERE)
NAMES = %w[ALLUSERSPROFILE APPDATA CommonProgramFiles CommonProgramFiles(x86) CommonProgramW6432 HOME HOMEDRIVE
           HOMEPATH LOCALAPPDATA ProgramData ProgramFiles ProgramFiles(x86) ProgramW6432 PUBLIC SystemDrive SystemRoot
           TEMP TMP USERPROFILE windir]
PEOPLE = %w[USERNAME USER COMPUTERNAME]
TMP = File.join(ENV['TMPDIR'] || '/tmp', "agvn-env-#{$$}")
DRIVE = File.join(TMP, 'drive_c')
NEW = ['', '/windows', '/Program Files', '/Program Files/Common Files', '/Program Files (x86)',
       '/Program Files (x86)/Common Files', '/users', '/users/Public', '/users/xuser', '/users/xuser/AppData',
       '/users/xuser/AppData/Roaming', '/users/xuser/AppData/Local', '/users/xuser/AppData/Local/Temp']
$failures = 0

def check(what, got, want)
  puts "#{got == want ? 'ok  ' : 'FAIL'} #{what}#{got == want ? '' : ": #{got.inspect}, want #{want.inspect}"}"
  $failures += 1 unless got == want
end

def remove(dir)
  (Dir.entries(dir) - %w[. ..]).each do |name|
    path = File.join(dir, name)
    File.directory?(path) ? remove(path) : File.delete(path)
  end
  Dir.rmdir(dir)
end

# Line 919 of the report's script, "Audio Extra (fixed)", then what it does with the folder
def rtp?
  File.directory?(File.join(File.join(ENV['CommonProgramFiles'], 'Enterbrain'), 'RGSS', 'Standard'))
end

Dir.mkdir(TMP)
NEW.each { |path| Dir.mkdir(DRIVE + path) }
(NAMES + PEOPLE).each { |name| ENV.delete(name) } # a PC with Windows has them, a phone has none
check 'without them the script stops, as in the report', (rtp? rescue $!.class), TypeError

ENV['TMP'] = '/data/local/tmp'
ENV['AGVN_RGSS_DRIVE_C'] = DRIVE
load SCRIPT
check 'with them it goes on, and finds no RTP on this drive', (rtp? rescue $!), false
check 'each variable is there', NAMES.reject { |name| ENV[name] }, []
folders = NAMES - %w[HOMEPATH TMP]
check 'and names a folder that is there', folders.reject { |name| File.directory?(ENV[name].to_s) }, []
check 'a variable the phone has stays', ENV['TMP'], '/data/local/tmp'
check 'the user\'s folders', %w[USERPROFILE APPDATA LOCALAPPDATA TEMP].map { |name| ENV[name][DRIVE.size..-1] },
      %w[/users/xuser /users/xuser/AppData/Roaming /users/xuser/AppData/Local /users/xuser/AppData/Local/Temp]
check 'the home folder in two parts, the old way', ENV['HOMEDRIVE'] + ENV['HOMEPATH'], ENV['USERPROFILE']
check 'program folders as a 32-bit program sees them', [ENV['ProgramFiles'], ENV['ProgramW6432']],
      [DRIVE + '/Program Files (x86)', DRIVE + '/Program Files']
check 'the user and the computer as Wine names them', PEOPLE.map { |name| ENV[name] }, %w[xuser xuser LOCALHOST]
check 'a name in any letter case', [ENV['AppData'], ENV['appdata'], ENV['COMMONPROGRAMFILES'], ENV['WinDir']],
      [ENV['APPDATA'], ENV['APPDATA'], ENV['CommonProgramFiles'], DRIVE + '/windows']
check 'a name nothing has is nil', ENV['AGVN_NO_SUCH_NAME'], nil
check 'nil is still no name', (ENV[nil] rescue $!.class), TypeError
Dir.mkdir(File.join(ENV['APPDATA'], 'Game'))
check 'a script makes its own folder in APPDATA', File.directory?(DRIVE + '/users/xuser/AppData/Roaming/Game'), true
remove(TMP)

puts($failures == 0 ? 'all passed' : "#{$failures} failed")
exit($failures == 0 ? 0 : 1)
