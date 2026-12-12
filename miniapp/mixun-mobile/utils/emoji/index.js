import bundledEmojiData from './emojiData.json'
// const fs = require('fs');
// const path = require('path');
// import axios from 'axios'

// const emojiFolder = './static/emoji';
// const emojiDataFile = 'emojiData.json';

// Valid emoji skintones
// const skintones = [
//   'Default',
//   'Light',
//   'Medium-Light',
//   'Medium',
//   'Medium-Dark',
//   'Dark',
// ]

// All valid Fluent Emoji styles
const styles = [
  '3D'
]

// Retrieve command-line arguments
// const args = process.argv.slice(2);

let emojiData = []

// Get all the folders in a directory
// async function getFolders(dir) {
//   return (await fs.readdir(dir, { withFileTypes: true }))
//     .filter((dir) => dir.isDirectory())
//     .map((dir) => dir.name);
// }

// Get all the files in a directory
// async function getFiles(dir) {
//   return (await fs.readdir(dir, { withFileTypes: true }))
//     .map((dir) => dir.name);
// }

// // Get all the emojis
// async function generateEmojiData() {
//   async function getEmojiData(name) {
//     const meta = JSON.parse(
//       (await fs.readFile(path.join(__dirname, emojiFolder, name, 'metadata.json'))).toString()
//     );
//     const { unicodeSkintones, unicode, glyph } = meta;
//     if (unicodeSkintones) {
//       let hasSkinToneFolder;
      
//       try {
//         await fs.stat(path.join(__dirname, emojiFolder, name, 'Default'));
//         hasSkinToneFolder = true;
//       } catch {
//         hasSkinToneFolder = false;
//       }
  
//       for (let i = 0; i < unicodeSkintones.length; i++) {
//         const skintoneCode = unicodeSkintones[i];
//         const skintone = skintones[i];
//         const glyphMod = String.fromCodePoint(
//           ...skintoneCode.split(' ').map((c) => parseInt(c, 16))
//         );
//         const folder = `${emojiFolder}/${name}${hasSkinToneFolder ? '/' + skintone : ''}`;
//         const emojiStyles = await getFolders(path.join(__dirname, folder));
//         let images = {}
//         for (let index = 0; index < emojiStyles.length; index++) {
//           const style = emojiStyles[index];
//           const image = await getFiles(path.join(__dirname, folder, style));
//           images[style] = image
//         }

//         emojiData.push({
//           glyph: glyphMod,
//           unicode,
//           folder: folder.replace(emojiFolder, ""),
//           images,
//           emojiStyles
//         })
//       }
//     } else {
//       const folder = `${emojiFolder}/${name}`;
//       const emojiStyles = await getFolders(path.join(__dirname, folder));
//       let images = {}
//       for (let index = 0; index < emojiStyles.length; index++) {
//         const style = emojiStyles[index];
//         const image = await getFiles(path.join(__dirname, folder, style));
//         images[style] = image
//       }

//       emojiData.push({
//         glyph,
//         unicode,
//         folder: folder.replace(emojiFolder, ""),
//         images,
//         emojiStyles
//       })
//     }
//   }

//   const emojiFolders = await getFolders(emojiFolder);
//   for (let i = 0; i < emojiFolders.length; i++) {
//     await getEmojiData(emojiFolders[i]);
//     console.log(`Processed ${i + 1} / ${emojiFolders.length}`);
//   }

//   // Save emojiData to json file
//   await fs.writeFile(path.join(__dirname, emojiDataFile), JSON.stringify(emojiData))
//   console.log(`Generated ${emojiDataFile}`)
// }
// Check if "--generate" argument is provided
// if so regenerate emoji data
// if (args.includes("--generate")) {
//   generateEmojiData();
// }

// Load emoji data from file
async function loadEmojiData() {
	// console.log(path.join(__dirname, emojiDataFile));
	// await axios.get('./emojiData.json').then((res) => {
	// 	emojiData = res.data
	// })
	emojiData = bundledEmojiData
  // emojiData = JSON.parse(
  //   (await fs.readFile(path.join(__dirname, emojiDataFile))).toString()
  // )
}

async function getEmoji(key, q, style) {
  await loadEmojiData();
  // Even if this is valid that does not mean that emoji has that style
  if (!styles.includes(style)) {

    return;
  }
  const data = emojiData.find(item => item[key] == q);
  if (!data) {

    return;
  }
  // const folder = `${data.folder}/${style}`;
  const image = data.images[style];
  if (image.length == 1) {
    return `/${image}`;
  } else {

    return;
  }
}

// Get image by glyph
async function fromGlyph(glyph, style='3D') {
  return await getEmoji('glyph', glyph, style);
}

// Get image by unicode
async function fromCode(code, style='3D') {
  code = code.toLowerCase();
  return await getEmoji('unicode', code, style);
}

export { fromGlyph, fromCode }
