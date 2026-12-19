/* Infinity Shell Android Share bridge. Injected by the GitHub Actions build. */
(function () {
  'use strict';
  if (window.__infinityShareBridgeInstalled) return;
  window.__infinityShareBridgeInstalled = true;

  function getCapPlugin() {
    try {
      return (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.InfinityShare) || null;
    } catch (_) {
      return null;
    }
  }

  function fileToBase64(file) {
    return new Promise(function (resolve, reject) {
      var reader = new FileReader();
      reader.onload = function () { resolve(String(reader.result || '')); };
      reader.onerror = function () { reject(reader.error || new Error('File read failed')); };
      reader.readAsDataURL(file);
    });
  }

  var origShare = navigator.share ? navigator.share.bind(navigator) : null;
  var origCanShare = navigator.canShare ? navigator.canShare.bind(navigator) : null;

  function canShare(data) {
    var plugin = getCapPlugin();
    if (plugin) return true;
    if (origCanShare) {
      try { return origCanShare(data); } catch (_) { return false; }
    }
    return false;
  }

  function share(data) {
    data = data || {};
    var plugin = getCapPlugin();
    if (plugin && typeof plugin.share === 'function') {
      var payload = {
        title: data.title ? String(data.title) : '',
        text: data.text ? String(data.text) : '',
        url: data.url ? String(data.url) : '',
        dialogTitle: data.title ? String(data.title) : 'Share'
      };
      if (data.files && data.files.length > 0 && typeof FileReader !== 'undefined') {
        var f = data.files[0];
        return fileToBase64(f).then(function (b64) {
          payload.fileBase64 = b64;
          payload.fileName = f.name || 'shared-file';
          payload.fileMime = f.type || 'application/octet-stream';
          return plugin.share(payload);
        }).then(function () { return undefined; });
      }
      return plugin.share(payload).then(function () { return undefined; });
    }
    if (origShare) return origShare(data);
    return Promise.reject(new Error('Share API is not available on this device.'));
  }

  try {
    Object.defineProperty(navigator, 'canShare', { configurable: true, value: canShare });
    Object.defineProperty(navigator, 'share', { configurable: true, value: share });
  } catch (_) {
    try {
      navigator.canShare = canShare;
      navigator.share = share;
    } catch (__) {}
  }

  window.InfinitySharePlugin = { share: share, canShare: canShare };
})();
