import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import RichOutput from '@/views/paiagent/components/RichOutput.vue'
const stubs={ElImage:{props:['src'],template:'<img :src="src" />'}}
describe('原调试结果展示兼容',()=>{
 it('历史JSON中的无扩展名多图全部预览，并展示音视频',()=>{
  const wrapper=mount(RichOutput,{props:{value:JSON.stringify({imageUrls:['https://media.example/resource/1','https://media.example/resource/2'],audioUrl:'https://media.example/audio',videoUrl:'https://media.example/video'})},global:{stubs}})
  expect(wrapper.findAll('img').map(image=>image.attributes('src'))).toEqual(['https://media.example/resource/1','https://media.example/resource/2'])
  expect(wrapper.find('audio').attributes('src')).toBe('https://media.example/audio')
  expect(wrapper.find('video').attributes('src')).toBe('https://media.example/video')
  wrapper.unmount()
 })
 it('恢复Markdown阅读并保持模型HTML为文本，拒绝脚本链接',()=>{
  const wrapper=mount(RichOutput,{props:{value:'## 标题\n\n**内容**\n\n<script>alert(1)</script>\n\n[恶意](javascript:alert(1))'},global:{stubs}})
  expect(wrapper.find('h2').text()).toBe('标题');expect(wrapper.find('strong').text()).toBe('内容')
  expect(wrapper.find('script').exists()).toBe(false);expect(wrapper.find('a[href^="javascript:"]').exists()).toBe(false)
  wrapper.unmount()
 })
})
