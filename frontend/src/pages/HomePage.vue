<script setup lang="ts">
function go(): void {
  alert('TEST !')
}
</script>

<template>
  <div class="p-8"> 
    <UButton @click="go">TEST</UButton>
  </div>
</template>