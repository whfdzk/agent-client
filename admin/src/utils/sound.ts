// 提示音是现场合成的，不用带音频文件。

let context: AudioContext | undefined

/** 响一个音。时间都是秒，delay 是过多久开始 */
function tone(ctx: AudioContext, frequency: number, delay: number) {
  const start = ctx.currentTime + delay
  const oscillator = ctx.createOscillator()
  const volume = ctx.createGain()
  oscillator.frequency.value = frequency
  // 音量很快升上去、再慢慢落下来，听着像轻敲一下；直接开关会有“啪”的杂音
  volume.gain.setValueAtTime(0.0001, start)
  volume.gain.exponentialRampToValueAtTime(0.12, start + 0.015)
  volume.gain.exponentialRampToValueAtTime(0.0001, start + 0.35)
  oscillator.connect(volume).connect(ctx.destination)
  oscillator.start(start)
  oscillator.stop(start + 0.4)
}

/** 来新工单响两下，高风险的多响一下、音更高 */
export async function playDing(urgent = false) {
  try {
    context ??= new AudioContext()
    // 浏览器规定：人没点过页面之前不许出声。点过以后要手动恢复一次
    if (context.state === 'suspended') await context.resume()
    const notes = urgent ? [880, 880, 1175] : [659, 880]
    notes.forEach((note, i) => tone(context!, note, i * 0.16))
  } catch {
    // 放不出声不影响干活，标题和角标还会提醒
  }
}
