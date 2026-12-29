/* The page a phone shows how its WebView reads films with (tools/agvn/thu-phim), run here with films of 16x16 made by ffmpeg.
 * Copyright (c) 2026 agvn.io - MIT License. Cases as in page_cases.js. */
const assert = require('assert'), fs = require('fs'), path = require('path');

const TEN = Buffer.from('GkXfo59ChoEBQveBAULygQRC84EIQoKEd2VibUKHgQJChYECGFOAZwEAAAAAAAS3EU2bdLpNu4tTq4QVSalmU6yBoU27i1OrhBZUrmtTrIHWTbuMU6uEElTDZ1OsggEyTb'
  + 'uMU6uEHFO7a1OsggRY7AEAAAAAAABZAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA'
  + 'AAAAAAAAAAAAAAAAAAAVSalmsCrXsYMPQkBNgIxMYXZmNjMuMS4xMDJXQYxMYXZmNjMuMS4xMDJEiYhAw4gAAAAAABZUrmvXrgEAAAAAAABO14EBc8WIPcOxkDfa6/acgQ'
  + 'AitZyDdW5kiIEAhoVWX1ZQOIOBASPjg4QdzWUA4JCwgRC6gRCagQJVsIRVuYEBVe6BAOwBAAAAAAAAAgAAElTDZ/pzc59jwIBnyJlFo4dFTkNPREVSRIeMTGF2ZjYzLjEu'
  + 'MTAyc3PVY8CLY8WIPcOxkDfa6/ZnyKBFo4dFTkNPREVSRIeTTGF2YzYzLjEuMTAyIGxpYnZweGfIoUWjiERVUkFUSU9ORIeTMDA6MDA6MTAuMDAwMDAwMDAwAB9DtnVBeO'
  + 'eBAKO9gQAAgPACAJ0BKhAAEAAARwiFhYiFhIgCAgJ1qgP4A/oCDU0YAP79bvP/45k3MMT/jm3/8WE8DijI//FRAKOVgQH0ALEBAAEQEAAYABhYL/QACAAAo5WBA+gAsQEA'
  + 'ARAQABgAGFgv9AAIAACjlYEF3ACxAQABEBAAGAAYWC/0AAgAAKO9gQfQgPACAJ0BKhAAEAAARwiFhYiFhIgCAgJ1qgP4A/oCDU0YAP79bvP/45k3MMT/jm3/8WE8DijI//'
  + 'FRAKOVgQnEALEBAAEQEAAYABhYL/QACAAAo5WBC7gAsQEAARAQABgAGFgv9AAIAACjlYENrACxAQABEBAAGAAYWC/0AAgAAKO9gQ+ggPACAJ0BKhAAEAAARwiFhYiFhIgC'
  + 'AgJ1qgP4A/oCDU0YAP79bvP/45k3MMT/jm3/8WE8DijI//FRAKOVgRGUALEBAAEQEAAYABhYL/QACAAAo5WBE4gAsQEAARAQABgAGFgv9AAIAAAfQ7Z1QSPnghV8o5WBAA'
  + 'AAsQEAARAQABgAGFgv9AAIAACjvYEB9IDwAgCdASoQABAAAEcIhYWIhYSIAgICdaoD+AP6Ag1NGAD+/W7z/+OZNzDE/45t//FhPA4oyP/xUQCjlYED6ACxAQABEBAAGAAY'
  + 'WC/0AAgAAKOVgQXcALEBAAEQEAAYABhYL/QACAAAo5WBB9AAsQEAARAQABgAGFgv9AAIAACjvYEJxIDwAgCdASoQABAAAEcIhYWIhYSIAgICdaoD+AP6Ag1NGAD+/W7z/+'
  + 'OZNzDE/45t//FhPA4oyP/xUQCjlYELuACxAQABEBAAGAAYWC/0AAgAAKOVgQ2sALEBAAEQEAAYABhYL/QACAAAo5WBD6AAsQEAARAQABgAGFgv9AAIAAAcU7tr2ruPs4EA'
  + 't4r3gQHxggGx8IEDu5CzggfQt4r3gQHxggGx8IGHu5Gzgg+gt4v3gQHxggGx8IIBC7uQs4IXcLeK94EB8YIDL/CBG7uQs4IfQLeK94EB8YIDL/CBnw==', 'base64'); // ten seconds
const ONE = Buffer.from('GkXfo59ChoEBQveBAULygQRC84EIQoKEd2VibUKHgQJChYECGFOAZwEAAAAAAAJUEU2bdLpNu4tTq4QVSalmU6yBoU27i1OrhBZUrmtTrIHWTbuMU6uEElTDZ1OsggEyTb'
  + 'uMU6uEHFO7a1OsggI+7AEAAAAAAABZAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA'
  + 'AAAAAAAAAAAAAAAAAAAVSalmsCrXsYMPQkBNgIxMYXZmNjMuMS4xMDJXQYxMYXZmNjMuMS4xMDJEiYhAj0AAAAAAABZUrmvXrgEAAAAAAABO14EBc8WIVWfKNL8rWvKcgQ'
  + 'AitZyDdW5kiIEAhoVWX1ZQOIOBASPjg4QO5rKA4JCwgRC6gRCagQJVsIRVuYEBVe6BAOwBAAAAAAAAAgAAElTDZ/pzc59jwIBnyJlFo4dFTkNPREVSRIeMTGF2ZjYzLjEu'
  + 'MTAyc3PVY8CLY8WIVWfKNL8rWvJnyKBFo4dFTkNPREVSRIeTTGF2YzYzLjEuMTAyIGxpYnZweGfIoUWjiERVUkFUSU9ORIeTMDA6MDA6MDEuMDAwMDAwMDAwAB9DtnVAh+'
  + 'eBAKO9gQAAgPACAJ0BKhAAEAAARwiFhYiFhIgCAgJ1qgP4A/oCDU0YAP79bvP/45k3MMT/jm3/8WE8DijI//FRAKOVgQD6ALEBAAIQVAAYABhYL/QACAAAo5WBAfQAsQEA'
  + 'AhBIABgAGFgv9AAIAACjlYEC7gCxAQACEBAAGAAYWC/0AAgAABxTu2uRu4+zgQC3iveBAfGCAbHwgQM=', 'base64');

module.exports = [{
  name: 'the film test page tells for each way whether a film plays, jumps and repeats',
  files: { 'index.html': fs.readFileSync(path.join(__dirname, '..', '..', 'thu-phim', 'index.html'), 'utf8')
      .replace('<script>', '<script>window.LONGEST = 2000;'), // less than these films need to get there by playing
    'byte.bin': Buffer.from(Array.from({ length: 256 }, (x, i) => i)),
    'dau.mp4': TEN, 'cuoi.mp4': TEN, 'phim.webm': TEN, 'lap.webm': ONE },
  async run(p) {
    await p.until('window.KET_QUA', 60000);
    const said = (await p.eval('KET_QUA')).map(line => line.split(' | '));
    const films = way => said.find(cells => cells[0] === way).slice(1), bytes = way => said.filter(cells => cells[0] === way)[1].slice(1);
    assert.deepStrictEqual(films('Đang dùng').map(cell => cell.slice(0, 4).trim()), ['HỎNG', 'HỎNG', 'HỎNG', 'ĐẠT'], films('Đang dùng').join());
    for (const way of ['Nạp cả phim trước', 'Từng khúc, WebView cắt'])
      assert.ok(films(way).every(cell => cell.startsWith('ĐẠT')), way + ': ' + films(way));
    assert.deepStrictEqual(bytes('Từng khúc, WebView cắt'), ['206: từ 1, 255 byte', '206: từ 100, 10 byte']);
    assert.strictEqual(bytes('Từng khúc, app cắt')[0], '206: từ 2, 254 byte', 'cut twice, as by WebView 154');
  },
}];
