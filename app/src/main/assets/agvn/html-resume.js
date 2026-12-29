/* AGVN Player - where the player was in an RPG Maker MV/MZ game. Copyright (c) 2026 agvn.io - MIT License.
 * Android ends an app in the background when it needs its memory, and a phone runs out of battery: what was played since
 * the last save was gone. As the player leaves the game, and at a nearly empty battery, the state is handed to the app
 * (window.AgvnResume, AgvnHtmlResume), in the text the engine saves. It is in no save slot: the game's own load screen
 * does not show it, and no save of the player's is ever written over. At the next start the app offers once to go on,
 * unless the player has saved since.
 * Only where the game itself could be saved: on the map, saving allowed, no event, message, transfer or battle. Not in a
 * game that saves by itself (MZ's autosave, a plugin named for it).
 * window.__agvnQuick: "Lưu nhanh" and "Tải nhanh" in the app's menu, the same state in another place of the app's own
 * (window.AgvnQuick, AgvnHtmlQuick), when the player asks. Each answers "ok", or "no" where it cannot be done now.
 */
(function () {
    'use strict';
    var app = window.AgvnResume;
    if (!app || window.__agvnResume) return;
    var offered = '', looking = 0, waiting = 0; // the scene the offer came over, until it is answered; timers

    function saves() { // the game by itself, now: "AutoSaveDisable" is a plugin too
        var system = window.$gameSystem, plugins = window.$plugins;
        return !!(system.isAutosaveEnabled && system.isAutosaveEnabled()) || Array.isArray(plugins) && plugins.some(function (p) {
            return p && p.status && /auto[-_ ]?save(?!.*(disable|off))/i.test(p.name);
        });
    }

    function onMap() {
        var SM = window.SceneManager;
        return !!(SM && window.Scene_Map && SM._scene instanceof window.Scene_Map) && started(SM._scene);
    }

    function started(scene) {
        return typeof scene.isStarted === 'function' ? scene.isStarted() : window.SceneManager.isCurrentSceneStarted();
    }

    function quiet() {
        return onMap() && !window.SceneManager.isSceneChanging() && !window.SceneManager._scene.isBusy()
            && !window.DataManager.isBattleTest() && !window.DataManager.isEventTest()
            && window.$gameSystem.isSaveEnabled() && !window.$gameParty.inBattle() && !window.$gamePlayer.isTransferring()
            && !window.$gameMessage.isBusy() && !window.$gameMap.isEventRunning() && window.$gamePlayer.canMove();
    }

    function state() {
        var system = window.$gameSystem, count = system._saveCount, text;
        system.onBeforeSave(); // the play time and the music
        system._saveCount = count; // which the game may show or count on: this is no save of the player's
        text = window.JsonEx.stringify(window.DataManager.makeSaveContents());
        return JSON.stringify({ slot: window.DataManager._lastAccessedId }) + '\n' + text;
    }

    function save() {
        try {
            return !(offered === 'map' || !quiet() || saves()) && app.write(state());
        } catch (e) {
            console.warn('[AGVN] the place in the game could not be kept: ' + e);
            return false;
        }
    }

    // the scene that brings the state back; the engine and the plugins take it for the load screen
    function scene(slot, contents, from) {
        function Resume() { this.initialize.apply(this, arguments); }
        var Base = window.Scene_Base.prototype;
        Resume.prototype = Object.create(Base);
        Resume.prototype.constructor = window.Scene_Load;
        Resume.prototype.start = function () {
            Base.start.call(this);
            var data = window.DataManager;
            try {
                data.createGameObjects();
                data.extractSaveContents(contents);
                if (data.correctDataErrors) data.correctDataErrors();
                if (slot !== undefined) data._lastAccessedId = slot;
                window.Scene_Load.prototype.reloadMapIfUpdated.call(this);
                this._loaded = true;
                window.SceneManager.goto(window.Scene_Map);
            } catch (e) {
                console.error(e);
                from.failed();
                data.createGameObjects();
                window.SceneManager.goto(window.Scene_Title);
            }
        };
        Resume.prototype.terminate = function () {
            Base.terminate.call(this);
            if (this._loaded) window.$gameSystem.onAfterLoad();
        };
        return Resume;
    }

    function answered() {
        offered = '';
        clearInterval(looking);
    }

    function load() {
        answered();
        bring(app);
    }

    function bring(from) {
        var text = String(from.read()), end = text.indexOf('\n'), SM = window.SceneManager, now = SM._scene, next;
        try {
            next = scene(JSON.parse(text.slice(0, end)).slot, window.JsonEx.parse(text.slice(end + 1)), from);
        } catch (e) {
            console.error(e);
            return from.failed();
        }
        if (now && now._commandWindow && now._commandWindow.deactivate) now._commandWindow.deactivate();
        if (now && now.fadeOutAll) now.fadeOutAll();
        (function go() { // not in place of a scene that is on its way
            if (SM.isSceneChanging()) setTimeout(go, 100);
            else SM.goto(next);
        })();
    }

    // the title screen; of a game without one, the scene that stays: 3 s of it, or the map
    function look() {
        var last = null, since = 0;
        looking = setInterval(function () {
            var SM = window.SceneManager, now = SM && SM._scene;
            if (!now || window.Scene_Boot && now instanceof window.Scene_Boot || SM.isSceneChanging() || !started(now)) return;
            if (offered) {
                if (offered === 'title' && onMap()) { // the player went on without it
                    answered();
                    app.over();
                } else app.offer(); // there again after a warning that took its place
                return;
            }
            if (now !== last) {
                last = now;
                since = Date.now();
            }
            if (!(window.Scene_Title && now instanceof window.Scene_Title) && !onMap() && Date.now() - since < 3000) return;
            offered = onMap() ? 'map' : 'title';
            app.offer();
        }, 300);
    }

    window.__agvnResume = {
        load: load,
        no: answered,
        /** The app is about to end the game. */
        keep: save,
        /** The battery is nearly empty: at the first quiet moment. */
        soon: function () {
            clearInterval(waiting);
            if (!save()) waiting = setInterval(function () { if (save()) clearInterval(waiting); }, 1000);
        }
    };
    window.__agvnQuick = {
        save: function () {
            try {
                return quiet() && window.AgvnQuick.write(state()) ? 'ok' : 'no';
            } catch (e) {
                console.warn('[AGVN] no quick save: ' + e);
                return 'no';
            }
        },
        load: function () {
            var SM = window.SceneManager, title = window.Scene_Title && SM && SM._scene instanceof window.Scene_Title;
            if (!SM || SM.isSceneChanging() || !(title ? started(SM._scene) : onMap())) return 'no';
            if (offered) { // the player goes on with this instead
                answered();
                app.over();
            }
            bring(window.AgvnQuick);
            return 'ok';
        }
    };
    document.addEventListener('visibilitychange', function () {
        if (document.visibilityState === 'hidden') save();
    }, true);
    if (app.has()) look();
})();
