/* AGVN Player - a page game has no way to the network past the app. Copyright (c) 2026 agvn.io - MIT License.
 * On the pages of every web game, before the game's scripts. WebView asks the app about each http(s) request, and the app
 * answers from the game's folder or refuses; a WebSocket is refused by the page's own rule (AgvnHtmlResponse.CSP). WebRTC
 * and WebTransport ask no one: they send packets wherever a script says, whatever that rule is. So their names are gone,
 * and a script that looks for them finds a browser that has none.
 * Not here: a frame that a script makes without a file, and WebTransport in a worker, have names of their own. */
['RTCPeerConnection', 'webkitRTCPeerConnection', 'WebTransport'].forEach(function (name) { delete window[name]; });
