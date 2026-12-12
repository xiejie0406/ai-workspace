// 原组件的 value/input 合同与 Vue3 modelValue/update:modelValue 的过渡桥接。
// 显式 :value、@input 仍可使用，迁移页面保持原交互；不保存第二份业务状态。
const legacyChildren = new WeakMap()
export default {
  beforeCreate() {
    this.__mixunLegacyEvents = new Map()
    if (this.$parent) {
      const children = legacyChildren.get(this.$parent) || []
      children.push(this)
      legacyChildren.set(this.$parent, children)
    }
  },
  beforeUnmount() {
    this.__mixunLegacyEvents?.clear()
    const siblings = this.$parent && legacyChildren.get(this.$parent)
    if (siblings) { const index = siblings.indexOf(this); if (index >= 0) siblings.splice(index, 1) }
    legacyChildren.delete(this)
  },
  computed: {
    $legacyModelValue: {
      get() { return this.modelValue === undefined ? this.value : this.modelValue },
      // 嵌套 uView 组件仍对该桥接值使用 v-model；仅向外转发，不修改 props。
      set(value) { this.$legacyEmit(value) }
    }
  },
  methods: {
    $legacyOn(name, callback) {
      const events = this.__mixunLegacyEvents
      events.set(name, [...(events.get(name) || []), callback])
    },
    $legacyTrigger(name, ...args) {
      for (const callback of this.__mixunLegacyEvents.get(name) || []) callback(...args)
    },
    $legacyEmit(value, ...args) {
      this.$emit('update:modelValue', value, ...args)
      this.$emit('input', value, ...args)
    }
  }
}

export function getLegacyChildren(instance) {
  const registered = instance && legacyChildren.get(instance)
  if (registered) return registered
  const result = []
  const visit = vnode => {
    if (!vnode || typeof vnode !== 'object') return
    if (vnode.component?.proxy) { result.push(vnode.component.proxy); return }
    if (Array.isArray(vnode.children)) vnode.children.forEach(visit)
  }
  visit(instance?.$?.subTree)
  return result
}
