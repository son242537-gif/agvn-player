/* AGVN Player - the music of an RPG Maker MZ game: how long it lets the player wait, and a way to have it begin sooner
 * (AgvnHtmlMusic). Copyright (c) 2026 agvn.io - MIT License. Loaded before html-compat.js (AgvnHtmlNode).
 * MZ lets the browser decode the whole song and only then plays it: seconds of silence for a long one on a weak phone.
 * The engine also has a decoder of its own (js/libs/vorbisdecoder.js, for browsers that do not know .ogg), which hands a
 * song over five seconds at a time. GameNative sends the music that way (PR 2514, GPL-3.0; read 29/12/2026): the idea is
 * theirs, this file is written anew from the engine's functions.
 * 1. Always: a song waited for a second or longer, longer than any before it, is told as a warning ("Gửi nhật ký" has it).
 * 2. Only when the player turned it on (window.__agvnMusicEarly): a long BGM or BGS goes through the engine's decoder.
 *    That one runs on one core and may cost more of the processor than the browser's. What it cannot do stays with the
 *    browser: a short sound, one that is not Vorbis; and a song it falls silent on goes back there.
 *    A song that goes on from its middle (after a battle, a loaded game) waits until that place is decoded: the engine
 *    would count the place within the first five seconds.
 *    And a song with no loop in its tags is told its whole length at once: the engine takes what is decoded so far for the
 *    song, and played its beginning again over its middle.
 */
(function () {
    'use strict';
    if (typeof document.addEventListener !== 'function') return;
    var MUSIC = /(^|\/)bg[ms]\//i, LONG = 512 * 1024, PATIENCE = 8000;
    var early = !!window.__agvnMusicEarly, longest = 1000;
    var USED = ['play', 'isReady', 'seek', '_startLoading', '_shouldUseDecoder', '_destroyDecoder', '_decodeAudioData',
        '_onDecode', '_onLoad', '_startPlaying', '_removeEndTimer', '_removeNodes'];

    function engine() { // a script has run: MV's WebAudio has other functions and is left alone
        var Sound = window.WebAudio && window.WebAudio.prototype;
        if (!Sound || !USED.every(function (name) { return typeof Sound[name] === 'function'; })) return;
        document.removeEventListener('load', engine, true);
        wrap(Sound);
    }
    document.addEventListener('load', engine, true);

    /** Seconds of the Ogg file in {buffer}, from its last page; 0 when that does not say. */
    function length(buffer, rate) {
        var bytes = new DataView(buffer);
        for (var i = bytes.byteLength - 27; i >= Math.max(0, bytes.byteLength - 70000); i--) {
            if (bytes.getUint32(i) === 0x4f676753) { // "OggS"
                return (bytes.getUint32(i + 6, true) + bytes.getUint32(i + 10, true) * 4294967296) / rate;
            }
        }
        return 0;
    }

    function wrap(Sound) {
        var was = {};
        USED.forEach(function (name) { was[name] = Sound[name]; });

        Sound._startLoading = function () {
            if (MUSIC.test(this._url)) {
                // length: Infinity until the whole file is here; offset: where in the song it is to begin
                this.__agvnMusic = { early: early && typeof VorbisDecoder === 'function', offset: 0, length: Infinity };
            }
            return was._startLoading.apply(this, arguments);
        };

        Sound._shouldUseDecoder = function () {
            var m = this.__agvnMusic;
            return !!(m && m.early) || was._shouldUseDecoder.apply(this, arguments);
        };

        Sound._decodeAudioData = function (buffer) {
            var m = this.__agvnMusic, whole = this._isLoaded;
            if (m && m.early) {
                if (!m.read && (!(this._sampleRate > 0) || whole && buffer.byteLength < LONG)) {
                    m.early = false; // not Vorbis, or decoded in no time
                    this._destroyDecoder();
                } else if (whole) {
                    m.length = length(buffer, this._sampleRate);
                    if (m.length > 0 && !(this._loopLength > 0)) { // no loop of its own: it is the whole song
                        this._loopStart = 0;
                        this._loopLength = Math.round(m.length * this._sampleRate);
                    }
                    watch(this, m);
                }
            }
            if (m && !m.read) m.read = performance.now();
            return was._decodeAudioData.apply(this, arguments);
        };

        Sound.isReady = function () {
            var m = this.__agvnMusic, ready = was.isReady.apply(this, arguments);
            return ready && !(m && m.early && m.offset > 0 && this._totalTime <= Math.min(m.offset, m.length - 1));
        };

        Sound._onLoad = function () { // tells those that wait for the sound
            if (!this.__agvnMusic || this.isReady()) return was._onLoad.apply(this, arguments);
        };

        Sound._onDecode = function () {
            var m = this.__agvnMusic, r = was._onDecode.apply(this, arguments);
            if (m && m.early && m.length < Infinity) watch(this, m);
            return r;
        };

        Sound.play = function (loop, offset) {
            var m = this.__agvnMusic;
            if (m) {
                m.offset = offset || 0;
                if (!this.isReady()) m.asked = performance.now();
            }
            return was.play.apply(this, arguments);
        };

        Sound._startPlaying = function () {
            var m = this.__agvnMusic;
            if (m && m.asked) told(m, this);
            return was._startPlaying.apply(this, arguments);
        };

        /** The decoder says nothing of what it cannot read: a song with nothing new for a while and not whole is given back. */
        function watch(sound, m) {
            clearTimeout(m.timer);
            m.timer = setTimeout(function () {
                if (sound.__agvnMusic !== m || !m.early || !sound._decoder) return; // another song by now
                if (sound._buffers.length && sound._totalTime >= m.length - 1) return;
                var plays = sound._isPlaying && sound._sourceNodes.length > 0, at = plays ? sound.seek() : 0;
                m.early = false;
                console.warn('[AGVN] nhạc nền: phần giải mã của game không đọc được bài này, để máy giải mã cả bài');
                sound._removeEndTimer();
                sound._removeNodes();
                sound._buffers = [];
                sound._totalTime = 0;
                was._startLoading.call(sound);
                if (plays) sound.play(sound._loop, at);
            }, PATIENCE);
        }
    }

    function told(m, sound) {
        var now = performance.now(), waited = now - m.asked, s = function (ms) { return (ms / 1000).toFixed(1); };
        m.asked = 0;
        if (waited < longest) return;
        longest = waited;
        console.warn('[AGVN] nhạc nền: chờ ' + s(waited) + ' giây mới có tiếng, riêng giải mã ' + s(now - m.read) + ' giây; '
            + (m.early ? 'phát từng đoạn' : 'giải mã cả bài ' + Math.round(sound._totalTime) + ' giây'));
    }
})();
