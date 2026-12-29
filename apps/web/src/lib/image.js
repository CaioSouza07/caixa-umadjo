export const COMPRESSIBLE_IMAGE_TYPES = ['image/jpeg', 'image/png']
export const MAX_IMAGE_SIDE = 1600
export const JPEG_QUALITY = 0.8

export function scaledSize(width, height, maxSide = MAX_IMAGE_SIDE) {
  const scale = Math.min(1, maxSide / Math.max(width, height))
  return {
    width: Math.max(1, Math.round(width * scale)),
    height: Math.max(1, Math.round(height * scale)),
  }
}

export function jpegFileName(name) {
  const base = name.replace(/\.[^./\\]*$/, '')
  return `${base || 'imagem'}.jpg`
}

function canvasToBlob(canvas, type, quality) {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => (blob ? resolve(blob) : reject(new Error('toBlob failed'))),
      type,
      quality,
    )
  })
}

export async function compressImage(file) {
  if (!COMPRESSIBLE_IMAGE_TYPES.includes(file.type)) return file

  let bitmap
  try {
    bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' })
    const { width, height } = scaledSize(bitmap.width, bitmap.height)
    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const context = canvas.getContext('2d')
    context.fillStyle = '#ffffff'
    context.fillRect(0, 0, width, height)
    context.drawImage(bitmap, 0, 0, width, height)
    const blob = await canvasToBlob(canvas, 'image/jpeg', JPEG_QUALITY)
    canvas.width = 0
    canvas.height = 0
    if (blob.size >= file.size) return file
    return new File([blob], jpegFileName(file.name), {
      type: 'image/jpeg',
      lastModified: file.lastModified,
    })
  } catch {
    return file
  } finally {
    bitmap?.close()
  }
}
