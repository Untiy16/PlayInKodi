// ==UserScript==
// @name         Play in Kodi
// @namespace    playinkodi
// @version      0.1.0
// @description  Finds playlists, videos and subtitles on a page and sends them to Kodi
// @match        *://*/*
// @run-at       document-start
// @grant        GM_xmlhttpRequest
// @grant        GM_getValue
// @grant        GM_setValue
// @grant        GM_registerMenuCommand
// @connect      *
// @updateURL    https://raw.githubusercontent.com/Untiy16/PlayInKodi/main/userscript/play-in-kodi.user.js
// @downloadURL  https://raw.githubusercontent.com/Untiy16/PlayInKodi/main/userscript/play-in-kodi.user.js
// ==/UserScript==

(function () {
    'use strict';

    const PLAYLIST_EXT = ['m3u', 'm3u8'];
    const VIDEO_EXT = ['mp4', 'mov', 'avi', 'wmv', 'mkv', 'webm', 'flv'];
    const SUBTITLE_EXT = ['vtt', 'srt', 'ass'];
    const MESSAGE_KEY = 'playInKodiMediaUrl';
    const SCAN_INTERVAL_MS = 1500;
    const SUBTITLE_DELAY_MS = 5000; // Kodi needs the video open before it accepts subtitles
    const NEW_VIDEO_GAP_MS = 15000;

    function getKind(url) {
        let parsed;
        try {
            parsed = new URL(url);
        } catch (e) {
            return null;
        }
        if (!/^https?:$/.test(parsed.protocol)) return null;
        const ext = parsed.pathname.split('.').pop().toLowerCase();
        if (PLAYLIST_EXT.includes(ext)) return 'playlist';
        if (VIDEO_EXT.includes(ext)) return 'video';
        if (SUBTITLE_EXT.includes(ext)) return 'subtitle';
        return null;
    }

    // ---------- Detection: runs in every frame ----------

    const isTop = window.top === window;
    const seen = new Set();

    function report(url) {
        if (!url || seen.has(url) || !getKind(url)) return;
        seen.add(url);
        if (isTop) {
            addMedia(url);
        } else {
            // Players usually live in an iframe, the button lives in the top page
            window.top.postMessage({ [MESSAGE_KEY]: url }, '*');
        }
    }

    function scanElements() {
        document.querySelectorAll('video, source, track').forEach((el) => {
            report(el.currentSrc);
            report(el.src);
        });
    }

    function startDetection() {
        try {
            new PerformanceObserver((list) => {
                list.getEntries().forEach((entry) => report(entry.name));
            }).observe({ type: 'resource', buffered: true });
        } catch (e) {
            console.warn('[Play in Kodi] resource detection is unavailable', e);
        }
        setInterval(scanElements, SCAN_INTERVAL_MS);
    }

    if (!isTop) {
        startDetection();
        return;
    }

    // ---------- Found media: top page only ----------

    const videos = [];
    const subtitles = [];

    function addMedia(url) {
        const kind = getKind(url);
        if (!kind) return;
        const list = kind === 'subtitle' ? subtitles : videos;
        if (list.some((item) => item.url === url)) return;
        list.push({ url, kind, time: Date.now() });
        if (videos.length) showButton();
    }

    // An HLS player loads the master playlist first and its quality/audio playlists
    // right after, so pick the first URL of the most recent burst.
    function getDefaultVideo() {
        const playlists = videos.filter((item) => item.kind === 'playlist');
        const list = playlists.length ? playlists : videos;
        let index = list.length - 1;
        while (index > 0 && list[index].time - list[index - 1].time < NEW_VIDEO_GAP_MS) index--;
        return list[index];
    }

    // ---------- Kodi ----------

    // One device per line: "192.168.1.10:8080 Living room"
    function parseDevices(text) {
        return text.split('\n').map((line) => line.trim()).filter(Boolean).map((line) => {
            const [address, ...name] = line.split(/\s+/);
            return {
                address: address.replace(/^https?:\/\//, '').replace(/\/+$/, ''),
                name: name.join(' ') || address,
            };
        });
    }

    function getDevices() {
        return parseDevices(GM_getValue('devices', ''));
    }

    function callKodi(address, method, params) {
        return new Promise((resolve, reject) => {
            GM_xmlhttpRequest({
                method: 'POST',
                url: `http://${address}/jsonrpc`,
                headers: { 'Content-Type': 'application/json' },
                data: JSON.stringify({ jsonrpc: '2.0', id: '1', method, params }),
                timeout: 10000,
                onload: (response) => {
                    if (response.status !== 200) {
                        reject(new Error(`Kodi answered HTTP ${response.status}`));
                        return;
                    }
                    let body;
                    try {
                        body = JSON.parse(response.responseText);
                    } catch (e) {
                        reject(new Error('The answer is not from Kodi'));
                        return;
                    }
                    if (body.error) reject(new Error(`Kodi: ${body.error.message}`));
                    else resolve(body.result);
                },
                onerror: (e) => reject(new Error(`Request failed or blocked ${(e && e.error) || ''}`.trim())),
                ontimeout: () => reject(new Error('No answer from Kodi (timeout)')),
            });
        });
    }

    async function play(device, videoUrl, subtitleUrl) {
        try {
            toast(`Sending to ${device.name}…`);
            await callKodi(device.address, 'Player.Open', { item: { file: videoUrl } });
            toast(`Playing on ${device.name}`);
        } catch (e) {
            toast(e.message, true);
            return;
        }
        if (!subtitleUrl) return;
        await new Promise((resolve) => setTimeout(resolve, SUBTITLE_DELAY_MS));
        try {
            await callKodi(device.address, 'Player.AddSubtitle', { playerid: 1, subtitle: subtitleUrl });
            toast('Subtitles added');
        } catch (e) {
            toast(`Subtitles: ${e.message}`, true);
        }
    }

    // ---------- UI ----------
    // Styles are set through JS because a page's CSP can block <style> tags.

    const FONT = 'font:16px -apple-system,system-ui,sans-serif;';
    const FIELD = `${FONT}box-sizing:border-box;width:100%;padding:10px;border:1px solid #555;border-radius:8px;background:#2c2c2e;color:#fff;`;
    const BUTTON = `${FONT}flex:1;padding:12px;border:0;border-radius:10px;cursor:pointer;`;

    let host;
    let root;
    let playButton;
    let panel;
    let toastBox;
    let toastTimer;

    function el(tag, css, props, children) {
        const node = document.createElement(tag);
        node.style.cssText = css || '';
        Object.assign(node, props || {});
        node.append(...(children || []));
        return node;
    }

    function getRoot() {
        if (!host) {
            host = el('div', 'all:initial;position:fixed;top:0;left:0;width:0;height:0;z-index:2147483647;');
            root = host.attachShadow({ mode: 'closed' });
        }
        if (!host.isConnected && document.documentElement) document.documentElement.append(host);
        return root;
    }

    function showButton() {
        const parent = getRoot();
        if (playButton) return;
        playButton = el('button',
            `${FONT}position:fixed;right:16px;bottom:calc(90px + env(safe-area-inset-bottom));padding:14px 18px;border:0;border-radius:28px;background:#2feba6;color:#003322;font-weight:600;box-shadow:0 3px 10px rgba(0,0,0,.4);cursor:pointer;`,
            { textContent: '▶ Kodi', onclick: onPlayClick });
        parent.append(playButton);
    }

    function onPlayClick() {
        const devices = getDevices();
        if (!devices.length) {
            openSettings();
        } else if (devices.length === 1 && videos.length === 1 && subtitles.length <= 1) {
            play(devices[0], videos[0].url, subtitles.length ? subtitles[0].url : '');
        } else {
            openPicker(devices);
        }
    }

    function toast(text, isError) {
        const parent = getRoot();
        if (toastBox) toastBox.remove();
        clearTimeout(toastTimer);
        toastBox = el('div',
            `${FONT}position:fixed;left:16px;right:16px;top:calc(16px + env(safe-area-inset-top));padding:12px 16px;border-radius:10px;color:#fff;text-align:center;background:${isError ? '#b3261e' : '#2c2c2e'};`,
            { textContent: text });
        parent.append(toastBox);
        toastTimer = setTimeout(() => toastBox.remove(), isError ? 8000 : 3000);
    }

    function closePanel() {
        if (panel) panel.remove();
        panel = null;
    }

    function openPanel(children) {
        closePanel();
        const sheet = el('div',
            `${FONT}position:absolute;left:0;right:0;bottom:0;max-width:600px;max-height:85%;margin:0 auto;box-sizing:border-box;overflow:auto;padding:16px 16px calc(16px + env(safe-area-inset-bottom));border-radius:16px 16px 0 0;background:#1c1c1e;color:#fff;display:flex;flex-direction:column;gap:12px;`,
            {}, children);
        panel = el('div', 'position:fixed;top:0;left:0;right:0;bottom:0;background:rgba(0,0,0,.5);', {
            onclick: (e) => { if (e.target === panel) closePanel(); },
        }, [sheet]);
        getRoot().append(panel);
    }

    function field(label, control) {
        return el('label', 'display:flex;flex-direction:column;gap:6px;', {}, [label, control]);
    }

    function select(options, selected) {
        const node = el('select', FIELD, {}, options.map(([value, text]) => el('option', '', { value, textContent: text })));
        node.value = selected;
        return node;
    }

    function describe(url) {
        const { hostname, pathname } = new URL(url);
        return `${pathname.split('/').slice(-2).join('/')} (${hostname})`;
    }

    function toOptions(items) {
        return items.map((item) => [item.url, describe(item.url)]);
    }

    function openPicker(devices) {
        const lastSubtitle = subtitles.length ? subtitles[subtitles.length - 1].url : '';
        const video = select(toOptions(videos), getDefaultVideo().url);
        const subtitle = select([['', 'None'], ...toOptions(subtitles)], lastSubtitle);
        const lastDevice = GM_getValue('lastDevice', '');
        const device = select(
            devices.map((item) => [item.address, item.name]),
            devices.some((item) => item.address === lastDevice) ? lastDevice : devices[0].address,
        );
        openPanel([
            field('Video', video),
            field('Subtitles', subtitle),
            field('Device', device),
            el('div', 'display:flex;gap:10px;', {}, [
                el('button', `${BUTTON}background:#3a3a3c;color:#fff;`, { textContent: 'Devices…', onclick: openSettings }),
                el('button', `${BUTTON}background:#2feba6;color:#003322;font-weight:600;`, {
                    textContent: '▶ Play',
                    onclick: () => {
                        GM_setValue('lastDevice', device.value);
                        const target = devices.find((item) => item.address === device.value);
                        closePanel();
                        play(target, video.value, subtitle.value);
                    },
                }),
            ]),
        ]);
    }

    function openSettings() {
        const input = el('textarea', `${FIELD}height:110px;`, {
            value: GM_getValue('devices', ''),
            placeholder: '192.168.1.10:8080 Living room',
            autocapitalize: 'off',
            spellcheck: false,
        });
        openPanel([
            field('Kodi devices, one per line: address:port name', input),
            el('div', 'display:flex;gap:10px;', {}, [
                el('button', `${BUTTON}background:#3a3a3c;color:#fff;`, {
                    textContent: 'Test',
                    onclick: async () => {
                        const results = await Promise.all(parseDevices(input.value).map((device) => (
                            callKodi(device.address, 'JSONRPC.Ping', {}).then(
                                () => ({ ok: true, text: `${device.name}: OK` }),
                                (e) => ({ ok: false, text: `${device.name}: ${e.message}` }),
                            )
                        )));
                        if (!results.length) toast('Enter a device first', true);
                        else toast(results.map((r) => r.text).join(' · '), results.some((r) => !r.ok));
                    },
                }),
                el('button', `${BUTTON}background:#2feba6;color:#003322;font-weight:600;`, {
                    textContent: 'Save',
                    onclick: () => {
                        GM_setValue('devices', input.value.trim());
                        closePanel();
                        toast('Saved');
                    },
                }),
            ]),
        ]);
    }

    // ---------- Start ----------

    window.addEventListener('message', (event) => {
        const url = event.data && event.data[MESSAGE_KEY];
        if (typeof url === 'string') addMedia(url);
    });
    GM_registerMenuCommand('Kodi devices', openSettings);
    startDetection();
    // Some sites rebuild the whole page and drop the button
    setInterval(() => { if (host && !host.isConnected) getRoot(); }, SCAN_INTERVAL_MS);
})();
