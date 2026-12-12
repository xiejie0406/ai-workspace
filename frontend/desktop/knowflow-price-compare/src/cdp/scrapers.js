const CDP = require('chrome-remote-interface');
const iconv = require('iconv-lite');

async function scrape1688({ port, keyword, limit }) {
  const url = `https://s.1688.com/selloffer/offer_search.htm?keywords=${encodeGbkURIComponent(keyword)}`;
  const items = await scrapePage({
    port,
    url,
    limit,
    expression: buildExtractorExpression('1688')
  });
  return { site: '1688', url, items };
}

async function scrapeTaobao({ port, keyword, limit }) {
  const url = `https://s.taobao.com/search?page=1&q=${encodeURIComponent(keyword)}&tab=all`;
  const items = await scrapePage({
    port,
    url,
    limit,
    expression: buildExtractorExpression('taobao')
  });
  return { site: 'taobao', url, items };
}

async function scrapePage({ port, url, limit, expression }) {
  const target = await CDP.New({ port });
  const client = await CDP({ port, target: target.webSocketDebuggerUrl });
  const { Page, Runtime } = client;

  try {
    await Page.enable();
    await Runtime.enable();
    const loadPromise = waitForLoad(Page, 20000);
    await Page.navigate({ url });
    await loadPromise;
    await sleep(2500);
    await autoScroll(Runtime);

    const result = await Runtime.evaluate({
      expression,
      awaitPromise: true,
      returnByValue: true
    });

    const value = result.result?.value || [];
    return value.slice(0, limit).map((item, index) => ({
      ...item,
      rank: index + 1
    }));
  } finally {
    await client.close();
  }
}

function waitForLoad(Page, timeoutMs) {
  return new Promise((resolve) => {
    const timer = setTimeout(resolve, timeoutMs);
    Page.loadEventFired(() => {
      clearTimeout(timer);
      resolve();
    });
  });
}

async function autoScroll(Runtime) {
  await Runtime.evaluate({
    expression: `new Promise((resolve) => {
      let count = 0;
      const timer = setInterval(() => {
        window.scrollBy(0, Math.floor(window.innerHeight * 0.8));
        count += 1;
        if (count >= 6) {
          clearInterval(timer);
          resolve(true);
        }
      }, 420);
    })`,
    awaitPromise: true
  });
}

function buildExtractorExpression(site) {
  if (site === 'taobao') {
    return `(() => {
      const parsePrice = (text) => {
        const normalized = String(text || '').replace(/,/g, ' ');
        const currencyIndex = normalized.search(/[¥￥]/);
        if (currencyIndex >= 0) {
          let started = false;
          let buffer = '';
          for (let i = currencyIndex + 1; i < normalized.length; i += 1) {
            const ch = normalized[i];
            if ((ch >= '0' && ch <= '9') || ch === '.') {
              started = true;
              buffer += ch;
              continue;
            }
            if (started && /\\s/.test(ch)) {
              continue;
            }
            if (started) {
              break;
            }
          }
          const value = Number(buffer);
          if (!Number.isNaN(value)) return value;
        }
        const fallback = normalized.match(/(\\d+(?:\\.\\d+)?)/);
        return fallback ? Number(fallback[1]) : null;
      };
      const clean = (text) => String(text || '').replace(/\\s+/g, ' ').trim();
      const splitLines = (text) => String(text || '').split(/\\n+/).map(clean).filter(Boolean);
      const pickTitle = (raw, fallback) => {
        const lines = splitLines(raw);
        return lines.find((line) => line.length >= 6
          && !/^[¥￥\\d]/.test(line)
          && !/(优惠券|人付款|已售|回头|包邮|退货|找相似|店铺|天猫|淘宝)/.test(line))
          || clean(fallback);
      };
      const pickShop = (raw) => {
        const lines = splitLines(raw);
        return lines.find((line) => /(旗舰店|专卖店|专营店|企业店|淘宝店)/.test(line)) || '';
      };
      const links = Array.from(document.querySelectorAll('a[href*="item.taobao.com"], a[href*="detail.tmall.com"], a[href*="click.simba.taobao.com"]'));
      const seen = new Set();
      return links.map((linkEl) => {
        const card = linkEl.closest('[class*="Card"], [class*="card"], [class*="item"], [data-index]') || linkEl.parentElement;
        const rawText = card?.innerText || linkEl.innerText || '';
        const title = pickTitle(linkEl.innerText || rawText, linkEl.getAttribute('title') || rawText);
        const imageEl = card?.querySelector('img');
        return {
          site: 'taobao',
          title,
          price: parsePrice(rawText),
          shop: pickShop(rawText),
          url: linkEl.href,
          image: imageEl?.src || imageEl?.getAttribute('src') || ''
        };
      }).filter((item) => {
        const key = item.title + '|' + item.url;
        if (!item.title || item.title.length < 6 || item.price === null || seen.has(key)) return false;
        seen.add(key);
        return true;
      });
    })()`;
  }

  return `(() => {
    const parsePrice = (text) => {
      const normalized = String(text || '').replace(/,/g, ' ');
      const currencyIndex = normalized.search(/[¥￥]/);
      if (currencyIndex >= 0) {
        let started = false;
        let buffer = '';
        for (let i = currencyIndex + 1; i < normalized.length; i += 1) {
          const ch = normalized[i];
          if ((ch >= '0' && ch <= '9') || ch === '.') {
            started = true;
            buffer += ch;
            continue;
          }
          if (started && /\\s/.test(ch)) {
            continue;
          }
          if (started) {
            break;
          }
        }
        const value = Number(buffer);
        if (!Number.isNaN(value)) return value;
      }
      const fallback = normalized.match(/(\\d+(?:\\.\\d+)?)/);
      return fallback ? Number(fallback[1]) : null;
    };
    const clean = (text) => String(text || '').replace(/\\s+/g, ' ').trim();
    const splitLines = (text) => String(text || '').split(/\\n+/).map(clean).filter(Boolean);
    const pickTitle = (raw, fallback) => {
      const lines = splitLines(raw);
      return lines.find((line) => line.length >= 6
        && !/^[¥￥\\d]/.test(line)
        && !/(首单减|回头率|验厂报告|找相似|优惠|起批|成交|店铺|公司)$/.test(line)
        && !/(供应商|采购|消息|官方|首页|插件|服务)/.test(line))
        || clean(fallback);
    };
    const pickShop = (raw) => {
      const lines = splitLines(raw);
      return lines.find((line) => /(公司|厂|商行|商贸|鞋业|服饰|旗舰店)$/.test(line)) || '';
    };
    const links = Array.from(document.querySelectorAll([
      'a[href*="detail.1688.com/offer/"]',
      'a[href*="/offer/"]',
      'a[href*="offerId="]',
      'a[href*="detail.m.1688.com/page/index.html"]',
      'a[href*="dj.1688.com"]'
    ].join(',')));
    const seen = new Set();
    return links.map((linkEl) => {
      const card = linkEl.closest('[data-offer-id], [data-ev-module], [class*="offer"], [class*="item"], [class*="card"]') || linkEl.parentElement;
      const rawText = card?.innerText || linkEl.innerText || '';
      const title = pickTitle(linkEl.innerText || rawText, linkEl.getAttribute('title') || rawText);
      const imageEl = card?.querySelector('img');
      return {
        site: '1688',
        title,
        price: parsePrice(rawText),
        shop: clean(card?.querySelector('[class*="company"], [class*="shop"], [class*="seller"]')?.innerText || pickShop(rawText)),
        url: linkEl.href,
        image: imageEl?.src || imageEl?.getAttribute('data-src') || imageEl?.getAttribute('data-lazy-src') || ''
      };
    }).filter((item) => {
      const key = item.title + '|' + item.url;
      if (!item.title || item.title.length < 6 || item.price === null || !item.url || seen.has(key)) return false;
      if (!/(detail\\.1688\\.com|detail\\.m\\.1688\\.com|dj\\.1688\\.com|offerId=)/.test(item.url)) return false;
      seen.add(key);
      return true;
    });
  })()`;
}

function encodeGbkURIComponent(value) {
  const buf = iconv.encode(String(value), 'gbk');
  let out = '';
  for (const byte of buf) {
    const ch = String.fromCharCode(byte);
    if (/^[A-Za-z0-9_.~-]$/.test(ch)) {
      out += ch;
    } else {
      out += `%${byte.toString(16).toUpperCase().padStart(2, '0')}`;
    }
  }
  return out;
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

module.exports = { scrape1688, scrapeTaobao };
