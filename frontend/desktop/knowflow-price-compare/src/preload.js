const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('priceAgent', {
  health: () => ipcRenderer.invoke('agent:health'),
  compare: (request) => ipcRenderer.invoke('agent:compare', request),
  openBrowser: () => ipcRenderer.invoke('agent:open-browser')
});
