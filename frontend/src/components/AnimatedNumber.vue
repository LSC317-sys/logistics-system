<template>
  <span ref="elRef">{{ displayValue }}</span>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'

const props = defineProps({
  value: { type: Number, default: 0 },
  duration: { type: Number, default: 500 }
})

const elRef = ref(null)
const displayValue = ref(props.value)
let animId = null

function animate(from, to) {
  if (animId) cancelAnimationFrame(animId)
  const start = performance.now()
  const diff = to - from

  function tick(now) {
    const elapsed = now - start
    const progress = Math.min(elapsed / props.duration, 1)
    // ease-out
    const eased = 1 - Math.pow(1 - progress, 3)
    displayValue.value = Math.round(from + diff * eased)
    if (progress < 1) animId = requestAnimationFrame(tick)
    else displayValue.value = to
  }

  animId = requestAnimationFrame(tick)
}

watch(() => props.value, (newVal, oldVal) => {
  animate(oldVal || 0, newVal || 0)
})

onMounted(() => {
  displayValue.value = props.value
})
</script>
