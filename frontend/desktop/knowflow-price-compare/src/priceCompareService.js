const { ensureBrowser } = require('./cdp/browserLauncher');
const { scrapeTaobao, scrape1688 } = require('./cdp/scrapers');

class PriceCompareService {
  constructor(options) {
    this.options = options;
    this.browserInfo = null;
  }

  async ensureBrowser() {
    this.browserInfo = await ensureBrowser(this.options);
    return this.browserInfo;
  }

  async health() {
    return {
      ok: true,
      app: 'yu-price-compare-desktop',
      controlPort: Number(process.env.PRICE_AGENT_PORT || 17388),
      cdpPort: this.options.port,
      browser: this.options.browser,
      browserRunning: Boolean(this.browserInfo)
    };
  }

  async compare(request = {}) {
    const keyword = String(request.keyword || '').trim();
    const limit = clamp(Number(request.limit || 12), 1, 30);
    if (!keyword) {
      throw new Error('keyword is required');
    }

    await this.ensureBrowser();
    const [ali1688, taobao] = await Promise.all([
      scrape1688({ port: this.options.port, keyword, limit }),
      scrapeTaobao({ port: this.options.port, keyword, limit })
    ]);

    const matches = matchProducts(ali1688.items, taobao.items);
    return {
      ok: true,
      keyword,
      capturedAt: new Date().toISOString(),
      sources: {
        ali1688,
        taobao
      },
      matches
    };
  }
}

function clamp(value, min, max) {
  if (!Number.isFinite(value)) {
    return min;
  }
  return Math.max(min, Math.min(max, value));
}

function matchProducts(aliItems, taobaoItems) {
  return aliItems.map((aliItem) => {
    const best = taobaoItems
      .map((taobaoItem) => ({
        taobaoItem,
        score: titleSimilarity(aliItem.title, taobaoItem.title)
      }))
      .sort((a, b) => b.score - a.score)[0];

    const taobaoItem = best?.taobaoItem || null;
    const priceGap = taobaoItem && aliItem.price != null && taobaoItem.price != null
      ? Number((taobaoItem.price - aliItem.price).toFixed(2))
      : null;
    const markupRate = priceGap != null && aliItem.price > 0
      ? Number((priceGap / aliItem.price).toFixed(4))
      : null;

    return {
      ali1688: aliItem,
      taobao: taobaoItem,
      similarity: best ? Number(best.score.toFixed(4)) : 0,
      priceGap,
      markupRate
    };
  }).sort((a, b) => b.similarity - a.similarity);
}

function titleSimilarity(a = '', b = '') {
  const aSet = bigrams(normalizeTitle(a));
  const bSet = bigrams(normalizeTitle(b));
  if (aSet.size === 0 || bSet.size === 0) {
    return 0;
  }
  let intersection = 0;
  for (const token of aSet) {
    if (bSet.has(token)) {
      intersection += 1;
    }
  }
  const union = new Set([...aSet, ...bSet]).size;
  return intersection / union;
}

function normalizeTitle(value) {
  return String(value)
    .toLowerCase()
    .replace(/[^\u4e00-\u9fa5a-z0-9]+/g, '')
    .trim();
}

function bigrams(value) {
  const result = new Set();
  if (value.length <= 2) {
    if (value) {
      result.add(value);
    }
    return result;
  }
  for (let i = 0; i < value.length - 1; i += 1) {
    result.add(value.slice(i, i + 2));
  }
  return result;
}

module.exports = { PriceCompareService };
