const keywordInput = document.querySelector('#keywordInput');
const limitInput = document.querySelector('#limitInput');
const compareBtn = document.querySelector('#compareBtn');
const exportBtn = document.querySelector('#exportBtn');
const openBrowserBtn = document.querySelector('#openBrowserBtn');
const statusLine = document.querySelector('#statusLine');
const matchBody = document.querySelector('#matchBody');

let latestResult = null;

openBrowserBtn.addEventListener('click', async () => {
  await withBusy(openBrowserBtn, '启动中...', async () => {
    await window.priceAgent.openBrowser();
    setStatus('浏览器已启动，可以登录 1688 / 淘宝后再执行采集');
  });
});

compareBtn.addEventListener('click', async () => {
  const keyword = keywordInput.value.trim();
  const limit = Number(limitInput.value || 12);
  if (!keyword) {
    setStatus('请输入商品关键词');
    keywordInput.focus();
    return;
  }

  await withBusy(compareBtn, '采集中...', async () => {
    exportBtn.disabled = true;
    matchBody.innerHTML = `<tr><td colspan="6" class="empty">正在打开搜索页并采集商品...</td></tr>`;
    latestResult = await window.priceAgent.compare({ keyword, limit });
    renderMatches(latestResult.matches || []);
    exportBtn.disabled = !latestResult.matches?.length;
    setStatus(`完成：1688 ${latestResult.sources.ali1688.items.length} 条，淘宝 ${latestResult.sources.taobao.items.length} 条，匹配 ${latestResult.matches.length} 条`);
  });
});

exportBtn.addEventListener('click', () => {
  if (!latestResult) {
    return;
  }
  const csv = buildCsv(latestResult.matches || []);
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `price-compare-${Date.now()}.csv`;
  link.click();
  URL.revokeObjectURL(url);
});

function renderMatches(matches) {
  if (!matches.length) {
    matchBody.innerHTML = `<tr><td colspan="6" class="empty">没有采集到可匹配结果。可能需要先登录，或页面选择器需要调整。</td></tr>`;
    return;
  }

  matchBody.innerHTML = matches.map((match) => {
    const ali = match.ali1688 || {};
    const taobao = match.taobao || {};
    return `<tr>
      <td>${productLink(ali)}<div class="muted">${escapeHtml(ali.shop || '')}</div></td>
      <td class="price">${formatPrice(ali.price)}</td>
      <td>${productLink(taobao)}<div class="muted">${escapeHtml(taobao.shop || '')}</div></td>
      <td class="price">${formatPrice(taobao.price)}</td>
      <td>${formatGap(match.priceGap, match.markupRate)}</td>
      <td>${Math.round((match.similarity || 0) * 100)}%</td>
    </tr>`;
  }).join('');
}

function productLink(item) {
  if (!item?.title) {
    return '<span class="muted">未匹配</span>';
  }
  const title = escapeHtml(item.title);
  return item.url ? `<a href="${escapeAttribute(item.url)}" target="_blank">${title}</a>` : title;
}

function formatPrice(value) {
  return value == null ? '-' : `¥${Number(value).toFixed(2)}`;
}

function formatGap(gap, rate) {
  if (gap == null) {
    return '-';
  }
  const percent = rate == null ? '' : ` / ${Math.round(rate * 100)}%`;
  return `<span class="price">¥${Number(gap).toFixed(2)}</span><span class="muted">${percent}</span>`;
}

function buildCsv(matches) {
  const rows = [
    ['1688商品', '1688价格', '1688链接', '淘宝商品', '淘宝价格', '淘宝链接', '差价', '加价率', '相似度']
  ];
  for (const match of matches) {
    rows.push([
      match.ali1688?.title || '',
      match.ali1688?.price ?? '',
      match.ali1688?.url || '',
      match.taobao?.title || '',
      match.taobao?.price ?? '',
      match.taobao?.url || '',
      match.priceGap ?? '',
      match.markupRate ?? '',
      match.similarity ?? ''
    ]);
  }
  return rows.map((row) => row.map(csvCell).join(',')).join('\r\n');
}

function csvCell(value) {
  const text = String(value ?? '');
  return `"${text.replace(/"/g, '""')}"`;
}

async function withBusy(button, text, task) {
  const oldText = button.textContent;
  button.disabled = true;
  button.textContent = text;
  try {
    await task();
  } catch (error) {
    setStatus(error.message || String(error));
  } finally {
    button.disabled = false;
    button.textContent = oldText;
  }
}

function setStatus(text) {
  statusLine.textContent = text;
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (char) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#039;'
  }[char]));
}

function escapeAttribute(value) {
  return escapeHtml(value).replace(/`/g, '&#096;');
}
