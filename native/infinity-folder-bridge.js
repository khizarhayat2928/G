/* Infinity Shell Android folder bridge. Injected by the GitHub Actions build. */
(function () {
  'use strict';
  if (window.__infinityFolderBridgeInstalled) return;
  window.__infinityFolderBridgeInstalled = true;

  let cachedPlugin = null;

  function getPlugin() {
    if (cachedPlugin) return cachedPlugin;
    const cap = window.Capacitor;
    if (!cap) return null;
    if (typeof cap.registerPlugin === 'function') {
      cachedPlugin = cap.registerPlugin('InfinityFolderPicker');
    } else if (cap.Plugins && cap.Plugins.InfinityFolderPicker) {
      cachedPlugin = cap.Plugins.InfinityFolderPicker;
    }
    return cachedPlugin;
  }

  function makeAbortError(message) {
    try {
      return new DOMException(message || 'Folder selection cancelled', 'AbortError');
    } catch (e) {
      const err = new Error(message || 'Folder selection cancelled');
      err.name = 'AbortError';
      return err;
    }
  }

  function isCancelError(err) {
    if (!err) return false;
    if (err.code === 'CANCELLED' || err.name === 'AbortError') return true;
    const msg = String(err.message || err).toLowerCase();
    return msg.includes('cancel');
  }

  const toBase64 = (blob) => new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || '');
      const comma = dataUrl.indexOf(',');
      resolve(comma >= 0 ? dataUrl.slice(comma + 1) : dataUrl);
    };
    reader.onerror = () => reject(reader.error || new Error('Unable to read file data'));
    reader.readAsDataURL(blob);
  });

  function sanitizeFilename(name) {
    return String(name || '').split(/[\\/]/).pop().trim();
  }

  class InfinityWritableFile {
    constructor(name, mimeType) {
      this.name = name;
      this.mimeType = mimeType || 'application/octet-stream';
      this.parts = [];
      this.closed = false;
    }

    async write(value) {
      if (this.closed) throw new Error('Stream is already closed');
      let data = value;
      if (value && typeof value === 'object' && !(value instanceof Blob) && !(value instanceof ArrayBuffer) && !ArrayBuffer.isView(value)) {
        if (value.type === 'write' && 'data' in value) {
          data = value.data;
        }
      }
      if (data instanceof Blob) {
        if (this.parts.length === 0 && data.type) this.mimeType = data.type;
        this.parts.push(data);
      } else if (data instanceof ArrayBuffer || ArrayBuffer.isView(data)) {
        this.parts.push(new Blob([data], { type: this.mimeType }));
      } else {
        this.parts.push(new Blob([String(data)], { type: this.mimeType }));
      }
    }

    async close() {
      if (this.closed) return;
      this.closed = true;
      const plugin = getPlugin();
      if (!plugin) throw new Error('Native folder picker plugin is not available');
      const blob = new Blob(this.parts, { type: this.mimeType });
      const base64 = await toBase64(blob);
      await plugin.writeFile({ filename: this.name, base64, mimeType: this.mimeType });
      this.parts = [];
    }

    async abort() {
      this.closed = true;
      this.parts = [];
    }
  }

  class InfinityFileHandle {
    constructor(name) {
      this.name = name;
      this.kind = 'file';
    }

    async createWritable() {
      return new InfinityWritableFile(this.name, 'application/octet-stream');
    }
  }

  class InfinityDirectoryHandle {
    constructor(name) {
      this.name = name || 'Selected Folder';
      this.kind = 'directory';
    }

    async queryPermission() {
      const plugin = getPlugin();
      if (!plugin) return 'denied';
      try {
        const info = await plugin.getSelectedDirectory();
        return info && info.selected ? 'granted' : 'prompt';
      } catch (e) {
        return 'denied';
      }
    }

    async requestPermission() {
      const current = await this.queryPermission();
      if (current === 'granted') return 'granted';
      const plugin = getPlugin();
      if (!plugin) return 'denied';
      try {
        const selected = await plugin.pickDirectory();
        if (selected && selected.name) this.name = selected.name;
        return 'granted';
      } catch (e) {
        return 'denied';
      }
    }

    async getFileHandle(name) {
      if (!name || /[\\/]/.test(name)) {
        throw new TypeError('A file name, not a path, is required');
      }
      return new InfinityFileHandle(name);
    }
  }

  // Only install window.showDirectoryPicker when Capacitor native bridge is present.
  if (getPlugin()) {
    window.showDirectoryPicker = async function () {
      const plugin = getPlugin();
      if (!plugin) throw new Error('Native folder picker plugin is not available');
      try {
        const selected = await plugin.pickDirectory();
        return new InfinityDirectoryHandle(selected && selected.name);
      } catch (err) {
        if (isCancelError(err)) {
          throw makeAbortError('Folder selection cancelled');
        }
        throw err;
      }
    };
  }

  window.InfinityNative = window.InfinityNative || {};

  window.InfinityNative.saveFile = async function (filename, _path, base64, mimeType) {
    const plugin = getPlugin();
    if (!plugin) {
      console.error('[InfinityFolderBridge] InfinityFolderPicker plugin unavailable');
      return false;
    }
    const cleanName = sanitizeFilename(filename);
    if (!cleanName) {
      console.error('[InfinityFolderBridge] Invalid filename:', filename);
      return false;
    }
    try {
      const result = await plugin.writeFile({
        filename: cleanName,
        base64: String(base64 || ''),
        mimeType: mimeType || 'application/octet-stream'
      });
      return !!(result && result.success);
    } catch (error) {
      console.error('[InfinityFolderBridge] saveFile failed', error);
      return false;
    }
  };

  window.InfinityNative.getSelectedDirectory = async function () {
    const plugin = getPlugin();
    if (!plugin) return { selected: false };
    try {
      return await plugin.getSelectedDirectory();
    } catch (error) {
      console.error('[InfinityFolderBridge] getSelectedDirectory failed', error);
      return { selected: false };
    }
  };

  window.InfinityNative.clearSelectedDirectory = async function () {
    const plugin = getPlugin();
    if (!plugin) return;
    try {
      await plugin.clearSelectedDirectory();
    } catch (error) {
      console.error('[InfinityFolderBridge] clearSelectedDirectory failed', error);
    }
  };
})();
