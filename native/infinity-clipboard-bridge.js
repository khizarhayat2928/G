/* Infinity Shell Android Clipboard bridge. Injected by the GitHub Actions build. */
(function () {
  'use strict';
  if (window.__infinityClipboardBridgeInstalled) return;
  window.__infinityClipboardBridgeInstalled = true;

  function getCapPlugin() {
    try {
      return (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.InfinityClipboard) || null;
    } catch (_) {
      return null;
    }
  }

  function execCopyFallback(text) {
    try {
      var ta = document.createElement('textarea');
      ta.value = text;
      ta.setAttribute('readonly', '');
      ta.style.position = 'fixed';
      ta.style.top = '-9999px';
      ta.style.left = '-9999px';
      document.body.appendChild(ta);
      ta.focus();
      ta.select();
      var ok = document.execCommand('copy');
      document.body.removeChild(ta);
      return ok;
    } catch (_) {
      return false;
    }
  }

  var origWrite = navigator.clipboard && navigator.clipboard.writeText ? navigator.clipboard.writeText.bind(navigator.clipboard) : null;
  var origRead = navigator.clipboard && navigator.clipboard.readText ? navigator.clipboard.readText.bind(navigator.clipboard) : null;

  function writeText(t) {
    var str = String(t == null ? '' : t);
    var plugin = getCapPlugin();
    if (plugin && typeof plugin.write === 'function') {
      return plugin.write({ value: str }).then(function () { return undefined; }).catch(function () {
        if (window.InfinityClipboard && typeof window.InfinityClipboard.copy === 'function') {
          window.InfinityClipboard.copy(str);
          return undefined;
        }
        if (execCopyFallback(str)) return undefined;
        if (origWrite) return origWrite(str);
      });
    }
    if (window.InfinityClipboard && typeof window.InfinityClipboard.copy === 'function') {
      try { window.InfinityClipboard.copy(str); return Promise.resolve(); } catch (_) {}
    }
    if (origWrite) {
      return origWrite(str).catch(function () { execCopyFallback(str); });
    }
    execCopyFallback(str);
    return Promise.resolve();
  }

  function readText() {
    var plugin = getCapPlugin();
    if (plugin && typeof plugin.read === 'function') {
      return plugin.read().then(function (res) {
        return res && typeof res.value === 'string' ? res.value : '';
      }).catch(function () {
        if (window.InfinityClipboard && typeof window.InfinityClipboard.read === 'function') {
          try { return String(window.InfinityClipboard.read() || ''); } catch (_) {}
        }
        if (origRead) return origRead().catch(function () { return ''; });
        return '';
      });
    }
    if (window.InfinityClipboard && typeof window.InfinityClipboard.read === 'function') {
      try { return Promise.resolve(String(window.InfinityClipboard.read() || '')); } catch (_) {}
    }
    if (origRead) return origRead().catch(function () { return ''; });
    return Promise.resolve('');
  }

  try {
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: { writeText: writeText, readText: readText }
    });
  } catch (_) {
    try {
      if (navigator.clipboard) {
        navigator.clipboard.writeText = writeText;
        navigator.clipboard.readText = readText;
      }
    } catch (__) {}
  }

  window.InfinityClipboardPlugin = { writeText: writeText, readText: readText };
})();
