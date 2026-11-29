/**
 * 把用户选的图片压成小方图。
 * asBlob=false → 返回 dataURL（存 localStorage 用）
 * asBlob=true  → 返回 Blob（塞进 FormData 上传用）
 */
export function compressImage(file, max = 256, quality = 0.86, asBlob = false) {
  return new Promise((resolve, reject) => {
    if (!file || !file.type?.startsWith('image/')) {
      reject(new Error('请选择图片文件'))
      return
    }

    const reader = new FileReader()
    reader.onerror = () => reject(new Error('读取失败'))
    reader.onload = () => {
      const img = new Image()
      img.onerror = () => reject(new Error('图片解析失败'))
      img.onload = () => {
        const scale = Math.min(1, max / Math.max(img.width, img.height))
        const w = Math.max(1, Math.round(img.width * scale))
        const h = Math.max(1, Math.round(img.height * scale))

        const canvas = document.createElement('canvas')
        canvas.width = w
        canvas.height = h
        const ctx = canvas.getContext('2d')
        ctx.drawImage(img, 0, 0, w, h)

        // 头像一律正方形裁切在显示层做（object-fit: cover），这里只压尺寸
        if (!asBlob) {
          resolve(canvas.toDataURL('image/jpeg', quality))
          return
        }
        canvas.toBlob(
          (blob) => (blob ? resolve(blob) : reject(new Error('图片压缩失败'))),
          'image/jpeg',
          quality
        )
      }
      img.src = reader.result
    }
    reader.readAsDataURL(file)
  })
}
