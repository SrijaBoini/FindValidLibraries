# FindValidLibraries - Android ELF Architecture Detector

## Overview
This Android app allows users to **pick a folder** containing `.so` files using the Android system folder picker. It then:
1. Validates if the file is an ELF file by checking the magic bytes `0x7F E L F`
2. Reads the `EI_DATA` field to determine endian format
3. Reads the `e_machine` field to determine CPU architecture
4. Displays the results in a list

---

## Algorithm
1. **Folder Selection**
    - Uses `ActivityResultContracts.OpenDocumentTree()` to open the Android folder picker.
    - Stores the URI and persists read permissions.

2. **File Iteration**
    - Uses `DocumentsContract.buildChildDocumentsUriUsingTree()` to query folder contents.
    - Filters only `.so` files.

3. **ELF Validation**
    - Reads the first 20 bytes of the file.
    - Validates:
        - `header[0] == 0x7F`
        - `header[1] == 'E'`
        - `header[2] == 'L'`
        - `header[3] == 'F'`

4. **Endian Handling**
    - Reads `EI_DATA` (byte 5) to determine endian format:
        - `1` = Little Endian
        - `2` = Big Endian

5. **Architecture Detection**
    - Reads `e_machine` (bytes at offset 18–19).
    - Maps values:
        - `0x03` → x86
        - `0x28` → armeabi-v7a
        - `0x3E` → x86_64
        - `0xB7` → arm64-v8a
        - `0x08` → mips
    - Any other value = Unknown

---

## Building & Running
Requirements:
- Android Studio **or** command-line Gradle
- Android SDK
- A connected Android device or emulator

### **Build**
```bash
make build
