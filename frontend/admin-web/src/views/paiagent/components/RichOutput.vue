<script setup lang="ts">
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'
import { normalizeExecutionValue, outputMedia } from '../utils/outputValue'
defineOptions({name:'PaiagentRichOutput'})
const props=defineProps<{ value: any; depth?: number; field?: string }>()
const depth=computed(()=>props.depth || 0), normalized=computed(()=>normalizeExecutionValue(props.value))
const media=computed(()=>outputMedia(normalized.value,props.field))
const safe=(value:string)=>{try{const url=new URL(value,location.origin);return ['http:','https:'].includes(url.protocol)?url.href:''}catch{return ''}}
const markdown=new MarkdownIt({html:false,breaks:true,linkify:true})
markdown.validateLink=value=>/^(https?:\/\/|mailto:|#|\/[^/])/i.test(value)
const rendered=computed(()=>typeof normalized.value==='string'?DOMPurify.sanitize(markdown.render(normalized.value),{FORBID_TAGS:['iframe','object','embed','form','input','button','script','style']}):'')
</script>
<template><div class="rich-output"><template v-if="media && safe(media.url)"><el-image v-if="media.kind==='image'" :src="safe(media.url)" fit="contain" :preview-src-list="[safe(media.url)]" /><audio v-else-if="media.kind==='audio'" controls preload="none" :src="safe(media.url)" /><video v-else-if="media.kind==='video'" controls preload="metadata" :src="safe(media.url)" /><a v-else :href="safe(media.url)" target="_blank" rel="noopener noreferrer">{{ media.url }}</a></template><template v-else-if="normalized && typeof normalized==='object' && depth < 6"><div v-for="(child,key) in normalized" :key="String(key)" class="value"><strong>{{ key }}</strong><PaiagentRichOutput :value="child" :field="Array.isArray(normalized)?field:String(key)" :depth="depth+1" /></div></template><div v-else-if="typeof normalized==='string'" class="markdown-output" v-html="rendered" /><pre v-else>{{ typeof normalized==='object'?JSON.stringify(normalized,null,2):normalized }}</pre></div></template>
<style scoped>pre{margin:6px 0;white-space:pre-wrap;overflow-wrap:anywhere;font-family:inherit}.rich-output{max-width:100%}.value{margin:8px 0;padding-left:10px;border-left:2px solid var(--el-border-color-lighter)}.value>strong{font-size:12px;color:var(--el-text-color-secondary)}video,.el-image{max-width:100%;max-height:300px}audio{max-width:100%;display:block}.markdown-output{overflow-wrap:anywhere}.markdown-output :deep(pre){overflow:auto;white-space:pre-wrap}.markdown-output :deep(img){max-width:100%}.markdown-output :deep(table){display:block;overflow:auto}</style>
