package terrain;

import dark.statics;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import wildtangent.webdriver.WT;
import wildtangent.webdriver.WTBitmap;
import wildtangent.webdriver.WTFile;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/UberImage.class */
public class UberImage {
    private String path;
    private WTFile data;
    private WTBitmap bitmap;
    private final int COLORTYPE_GREYSCALE = 0;
    private final int COLORTYPE_RGB = 2;
    private final int COLORTYPE_PALETTE = 3;
    private final int COLORTYPE_GREYSCALEALPHA = 4;
    private final int COLORTYPE_RGBA = 6;
    private final int RED = 0;
    private final int GREEN = 1;
    private final int BLUE = 2;
    private final int ALPHA = 3;
    private String[] colortype_descriptions;
    public byte[] pngBitmapData;
    private boolean not_iend;
    public int img_width;
    public int img_height;
    private byte img_bitdepth;
    private byte img_colortype;
    private byte img_compressionmethod;
    private byte img_filtermethod;
    private byte img_interlacemethod;
    private char img_compressionflags;
    private char img_flagscheckbits;
    private char img_compresseddatablocks;
    private int img_checkvalue;
    private char[][] img_palette;
    private byte[] temp_byte_data;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/terrain/UberImage$FileIO.class */
    public class FileIO {
        int pngIndex;
        char[] pngData;
        boolean eof;
        final UberImage this$0;

        public char ReadChar() {
            this.pngIndex++;
            return this.pngData[this.pngIndex - 1];
        }

        public boolean Eof() {
            return this.eof;
        }

        public FileIO(UberImage uberImage) {
            this.this$0 = uberImage;
            uberImage.getClass();
        }

        public FileIO(UberImage uberImage, byte[] bArr) {
            this.this$0 = uberImage;
            uberImage.getClass();
            this.pngData = ByteArrayToCharArray(bArr);
        }

        public int ReadInt() {
            char[] cArrReadBytes = ReadBytes(4);
            if (this.eof) {
                return 0;
            }
            return (cArrReadBytes[0] << 24) | (cArrReadBytes[1] << 16) | (cArrReadBytes[2] << '\b') | cArrReadBytes[3];
        }

        public String ReadString() {
            String string = "";
            while (!Eof() && this.pngData[this.pngIndex] != 0) {
                string = new StringBuffer().append(string).append("").append(this.pngData[this.pngIndex]).toString();
                this.pngIndex++;
            }
            this.pngIndex++;
            return string;
        }

        public byte ReadByte() {
            this.pngIndex++;
            return (byte) this.pngData[this.pngIndex - 1];
        }

        public float ReadFloat() {
            int iReadInt = ReadInt();
            if (this.eof) {
                return 0.0f;
            }
            return Float.intBitsToFloat(iReadInt);
        }

        public void AdvanceBytes(int i) {
            this.pngIndex += i;
        }

        public byte[] ReadSignedBytes(int i) {
            byte[] bArr = new byte[i];
            int i2 = 0;
            while (i2 < i && this.pngIndex < this.pngData.length) {
                bArr[i2] = (byte) this.pngData[this.pngIndex];
                i2++;
                this.pngIndex++;
            }
            this.eof = this.pngData.length <= this.pngIndex;
            if (this.eof) {
                return null;
            }
            return bArr;
        }

        public char[] ReadBytes(int i) {
            char[] cArr = new char[i];
            int i2 = 0;
            while (i2 < i && this.pngIndex < this.pngData.length) {
                cArr[i2] = this.pngData[this.pngIndex];
                i2++;
                this.pngIndex++;
            }
            this.eof = this.pngData.length <= this.pngIndex;
            if (this.eof) {
                return null;
            }
            return cArr;
        }

        /* JADX WARN: Multi-variable type inference failed */
        /* JADX WARN: Type inference failed for: r2v3 */
        /* JADX WARN: Type inference failed for: r2v8, types: [int] */
        char[] ByteArrayToCharArray(byte[] bArr) {
            char[] cArr = new char[bArr.length];
            for (int i = 0; i < bArr.length; i++) {
                cArr[i] = (char) (bArr[i] < 0 ? (bArr[i] ? 1 : 0) + 256 : bArr[i]);
            }
            return cArr;
        }

        public int ReadShort() {
            char[] cArrReadBytes = ReadBytes(2);
            if (this.eof) {
                return 0;
            }
            return (cArrReadBytes[0] << '\b') | cArrReadBytes[1];
        }
    }

    public void Blur(WT wt) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 1; i < this.img_height - 1; i++) {
            for (int i2 = 1; i2 < this.img_width - 1; i2++) {
                int iUnsign = unsign(SrcVal(i2 + 1, i, 0)) + unsign(SrcVal(i2 - 1, i, 0)) + unsign(SrcVal(i2, i + 1, 0)) + unsign(SrcVal(i2, i - 1, 0)) + unsign(SrcVal(i2, i, 0));
                int i3 = iUnsign / 5;
                int iUnsign2 = ((((unsign(SrcVal(i2 + 1, i, 1)) + unsign(SrcVal(i2 - 1, i, 1))) + unsign(SrcVal(i2, i + 1, 1))) + unsign(SrcVal(i2, i - 1, 1))) + unsign(SrcVal(i2, i, 1))) / 5;
                int iUnsign3 = ((((unsign(SrcVal(i2 + 1, i, 2)) + unsign(SrcVal(i2 - 1, i, 2))) + unsign(SrcVal(i2, i + 1, 2))) + unsign(SrcVal(i2, i - 1, 2))) + unsign(SrcVal(i2, i, 2))) / 5;
                this.pngBitmapData[si(i2, i, 0)] = (byte) (i3 % 256);
                this.pngBitmapData[si(i2, i, 1)] = (byte) (iUnsign2 % 256);
                this.pngBitmapData[si(i2, i, 2)] = (byte) (iUnsign3 % 256);
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    public WTBitmap GetBitmap(WT wt) {
        if (this.data != null && this.data.isLoaded()) {
            createBitmap(wt);
        }
        return this.bitmap;
    }

    public void MakeStatic() {
        this.data = null;
        this.pngBitmapData = null;
    }

    private boolean headerMatch(char c, char c2, char c3, char c4, char[] cArr) {
        return cArr.length == 4 && c == cArr[0] && c2 == cArr[1] && c3 == cArr[2] && c4 == cArr[3];
    }

    public void ConvertToGreyScale2(WT wt, float f) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 0; i < this.img_height; i++) {
            for (int i2 = 0; i2 < this.img_width; i2++) {
                char cUnsign = unsign(SrcVal(i2, i, 0));
                if (unsign(SrcVal(i2, i, 1)) > cUnsign) {
                    cUnsign = unsign(SrcVal(i2, i, 1));
                }
                if (unsign(SrcVal(i2, i, 2)) > cUnsign) {
                    cUnsign = unsign(SrcVal(i2, i, 2));
                }
                int i3 = (int) (cUnsign * f);
                if (i3 < 0) {
                    i3 = 0;
                }
                if (i3 > 255) {
                    i3 = 255;
                }
                this.pngBitmapData[si(i2, i, 0)] = (byte) (i3 % 256);
                this.pngBitmapData[si(i2, i, 1)] = (byte) (i3 % 256);
                this.pngBitmapData[si(i2, i, 2)] = (byte) (i3 % 256);
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    private byte RawVal(int i, int i2, int i3) {
        try {
            switch (this.img_colortype) {
                case 0:
                    if (i3 == 3) {
                        return (byte) -1;
                    }
                    return this.temp_byte_data[(i2 * this.img_width) + i + i2 + 1];
                case 1:
                case 5:
                default:
                    return (byte) 0;
                case 2:
                    if (i3 == 3) {
                        return (byte) -1;
                    }
                    return this.temp_byte_data[(((i2 * this.img_width) + i) * 3) + i3 + i2 + 1];
                case 3:
                    if (i3 == 3) {
                        return (byte) -1;
                    }
                    return (byte) this.img_palette[unsign(this.temp_byte_data[(i2 * this.img_width) + i + i2 + 1])][i3];
                case 4:
                    return this.temp_byte_data[(((i2 * this.img_width) + i) * 2) + i3 + i2 + 1];
                case 6:
                    return this.temp_byte_data[(((i2 * this.img_width) + i) * 4) + i3 + i2 + 1];
            }
        } catch (Exception unused) {
            return (byte) 0;
        }
    }

    public void enableTextureOpacityMask(boolean z) {
        if (this.bitmap != null) {
            this.bitmap.enableTextureTranslucency(z);
        }
    }

    public UberImage() {
        this.COLORTYPE_GREYSCALE = 0;
        this.COLORTYPE_RGB = 2;
        this.COLORTYPE_PALETTE = 3;
        this.COLORTYPE_GREYSCALEALPHA = 4;
        this.COLORTYPE_RGBA = 6;
        this.RED = 0;
        this.GREEN = 1;
        this.BLUE = 2;
        this.ALPHA = 3;
        this.colortype_descriptions = new String[]{"Greyscale", "Unknown", "RGB", "Paletted", "Greyscale+Alpha", "Unknown", "RGB+Alpha"};
        new FileIO(this);
    }

    public UberImage(WT wt, String str) {
        this.COLORTYPE_GREYSCALE = 0;
        this.COLORTYPE_RGB = 2;
        this.COLORTYPE_PALETTE = 3;
        this.COLORTYPE_GREYSCALEALPHA = 4;
        this.COLORTYPE_RGBA = 6;
        this.RED = 0;
        this.GREEN = 1;
        this.BLUE = 2;
        this.ALPHA = 3;
        this.colortype_descriptions = new String[]{"Greyscale", "Unknown", "RGB", "Paletted", "Greyscale+Alpha", "Unknown", "RGB+Alpha"};
        this.path = str;
        this.data = wt.readFile(this.path, statics.READ_TYPE);
        this.bitmap = wt.createBlankBitmap(1, 1);
        this.bitmap.setColor(255, 0, 255);
    }

    public UberImage(WT wt, UberImage uberImage) {
        this.COLORTYPE_GREYSCALE = 0;
        this.COLORTYPE_RGB = 2;
        this.COLORTYPE_PALETTE = 3;
        this.COLORTYPE_GREYSCALEALPHA = 4;
        this.COLORTYPE_RGBA = 6;
        this.RED = 0;
        this.GREEN = 1;
        this.BLUE = 2;
        this.ALPHA = 3;
        this.colortype_descriptions = new String[]{"Greyscale", "Unknown", "RGB", "Paletted", "Greyscale+Alpha", "Unknown", "RGB+Alpha"};
        this.path = uberImage.path;
        this.data = null;
        this.bitmap = wt.createBlankBitmap(uberImage.img_width, uberImage.img_height);
        System.arraycopy(uberImage.pngBitmapData, 0, this.pngBitmapData, 0, this.pngBitmapData.length);
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    private void ReadChunk(FileIO fileIO) {
        char cUnsign;
        char cUnsign2;
        char cUnsign3;
        char cUnsign4;
        char cUnsign5;
        char cUnsign6;
        int iUnsign;
        int iUnsign2;
        int iUnsign3;
        int iUnsign4;
        int iUnsign5;
        int iUnsign6;
        int iReadInt = fileIO.ReadInt();
        char[] cArrReadBytes = fileIO.ReadBytes(4);
        if (headerMatch('I', 'H', 'D', 'R', cArrReadBytes)) {
            this.img_width = fileIO.ReadInt();
            this.img_height = fileIO.ReadInt();
            this.img_bitdepth = fileIO.ReadByte();
            this.img_colortype = fileIO.ReadByte();
            this.img_compressionmethod = fileIO.ReadByte();
            this.img_filtermethod = fileIO.ReadByte();
            this.img_interlacemethod = fileIO.ReadByte();
        } else if (headerMatch('P', 'L', 'T', 'E', cArrReadBytes)) {
            if (iReadInt % 3 != 0) {
                System.out.println("  palette is a corrupt width");
            } else {
                this.img_palette = new char[iReadInt / 3][3];
                for (int i = 0; i < iReadInt / 3; i++) {
                    this.img_palette[i][0] = fileIO.ReadChar();
                    this.img_palette[i][1] = fileIO.ReadChar();
                    this.img_palette[i][2] = fileIO.ReadChar();
                }
            }
        } else if (headerMatch('t', 'E', 'X', 't', cArrReadBytes)) {
            fileIO.ReadBytes((iReadInt - fileIO.ReadString().length()) - 1);
        } else if (headerMatch('t', 'I', 'M', 'E', cArrReadBytes)) {
            fileIO.ReadShort();
            fileIO.ReadByte();
            fileIO.ReadByte();
            fileIO.ReadByte();
            fileIO.ReadByte();
            fileIO.ReadByte();
        } else if (headerMatch('p', 'H', 'Y', 's', cArrReadBytes)) {
            fileIO.ReadInt();
            fileIO.ReadInt();
            fileIO.ReadByte();
        } else if (headerMatch('I', 'E', 'N', 'D', cArrReadBytes)) {
            this.not_iend = false;
        } else if (headerMatch('I', 'D', 'A', 'T', cArrReadBytes)) {
            try {
                byte[] bArrReadSignedBytes = fileIO.ReadSignedBytes(iReadInt);
                Inflater inflater = new Inflater();
                inflater.setInput(bArrReadSignedBytes);
                switch (this.img_colortype) {
                    case 0:
                    case 3:
                        this.temp_byte_data = new byte[(this.img_width + 1) * this.img_height];
                        break;
                    case 1:
                    case 5:
                    default:
                        return;
                    case 2:
                        this.temp_byte_data = new byte[(this.img_width * this.img_height * 3) + this.img_width];
                        break;
                    case 4:
                        this.temp_byte_data = new byte[(this.img_width * this.img_height * 2) + this.img_width];
                        break;
                    case 6:
                        this.temp_byte_data = new byte[(this.img_width * this.img_height * 4) + this.img_width];
                        break;
                }
                try {
                    inflater.inflate(this.temp_byte_data);
                } catch (DataFormatException e) {
                    System.out.println(e.toString());
                }
                this.pngBitmapData = new byte[this.img_width * this.img_height * 4];
                for (int i2 = 0; i2 < this.img_height; i2++) {
                    byte b = 0;
                    switch (this.img_colortype) {
                        case 0:
                        case 3:
                            b = this.temp_byte_data[(i2 * this.img_width) + i2];
                            break;
                        case 2:
                            b = this.temp_byte_data[(i2 * this.img_width * 3) + i2];
                            break;
                        case 4:
                            b = this.temp_byte_data[(i2 * this.img_width * 2) + i2];
                            break;
                        case 6:
                            b = this.temp_byte_data[(i2 * this.img_width * 4) + i2];
                            break;
                    }
                    switch (b) {
                        case 0:
                            for (int i3 = 0; i3 < this.img_width; i3++) {
                                this.pngBitmapData[si(i3, i2, 0)] = RawVal(i3, i2, 0);
                                this.pngBitmapData[si(i3, i2, 1)] = RawVal(i3, i2, 1);
                                this.pngBitmapData[si(i3, i2, 2)] = RawVal(i3, i2, 2);
                                this.pngBitmapData[si(i3, i2, 3)] = -1;
                            }
                            break;
                        case 1:
                            for (int i4 = 0; i4 < this.img_width; i4++) {
                                if (i4 > 0) {
                                    iUnsign4 = unsign(RawVal(i4, i2, 0)) + SrcVal(i4 - 1, i2, 0);
                                    iUnsign5 = unsign(RawVal(i4, i2, 1)) + SrcVal(i4 - 1, i2, 1);
                                    iUnsign6 = unsign(RawVal(i4, i2, 2)) + SrcVal(i4 - 1, i2, 2);
                                } else {
                                    iUnsign4 = unsign(RawVal(i4, i2, 0));
                                    iUnsign5 = unsign(RawVal(i4, i2, 1));
                                    iUnsign6 = unsign(RawVal(i4, i2, 2));
                                }
                                this.pngBitmapData[si(i4, i2, 0)] = (byte) iUnsign4;
                                this.pngBitmapData[si(i4, i2, 1)] = (byte) iUnsign5;
                                this.pngBitmapData[si(i4, i2, 2)] = (byte) iUnsign6;
                                this.pngBitmapData[si(i4, i2, 3)] = -1;
                            }
                            break;
                        case 2:
                            for (int i5 = 0; i5 < this.img_width; i5++) {
                                int iUnsign7 = unsign(SrcVal(i5, i2 - 1, 0)) + unsign(RawVal(i5, i2, 0));
                                int iUnsign8 = unsign(SrcVal(i5, i2 - 1, 1)) + unsign(RawVal(i5, i2, 1));
                                int iUnsign9 = unsign(SrcVal(i5, i2 - 1, 2)) + unsign(RawVal(i5, i2, 2));
                                this.pngBitmapData[si(i5, i2, 0)] = (byte) iUnsign7;
                                this.pngBitmapData[si(i5, i2, 1)] = (byte) iUnsign8;
                                this.pngBitmapData[si(i5, i2, 2)] = (byte) iUnsign9;
                                this.pngBitmapData[si(i5, i2, 3)] = -1;
                            }
                            break;
                        case 3:
                            for (int i6 = 0; i6 < this.img_width; i6++) {
                                if (i6 > 0) {
                                    char cUnsign7 = unsign(SrcVal(i6, i2 - 1, 0));
                                    char cUnsign8 = unsign(SrcVal(i6, i2 - 1, 1));
                                    char cUnsign9 = unsign(SrcVal(i6, i2 - 1, 2));
                                    char cUnsign10 = unsign(SrcVal(i6 - 1, i2, 0));
                                    char cUnsign11 = unsign(SrcVal(i6 - 1, i2, 1));
                                    char cUnsign12 = unsign(SrcVal(i6 - 1, i2, 2));
                                    iUnsign = (unsign(RawVal(i6, i2, 0)) + ((cUnsign10 + cUnsign7) / 2)) % 256;
                                    iUnsign2 = (unsign(RawVal(i6, i2, 1)) + ((cUnsign11 + cUnsign8) / 2)) % 256;
                                    iUnsign3 = (unsign(RawVal(i6, i2, 2)) + ((cUnsign12 + cUnsign9) / 2)) % 256;
                                } else {
                                    char cUnsign13 = unsign(SrcVal(i6, i2 - 1, 0));
                                    char cUnsign14 = unsign(SrcVal(i6, i2 - 1, 1));
                                    char cUnsign15 = unsign(SrcVal(i6, i2 - 1, 2));
                                    iUnsign = (cUnsign13 / 2) + unsign(RawVal(i6, i2, 0));
                                    iUnsign2 = (cUnsign14 / 2) + unsign(RawVal(i6, i2, 1));
                                    iUnsign3 = (cUnsign15 / 2) + unsign(RawVal(i6, i2, 2));
                                }
                                this.pngBitmapData[si(i6, i2, 0)] = (byte) (iUnsign % 256);
                                this.pngBitmapData[si(i6, i2, 1)] = (byte) (iUnsign2 % 256);
                                this.pngBitmapData[si(i6, i2, 2)] = (byte) (iUnsign3 % 256);
                                this.pngBitmapData[si(i6, i2, 3)] = -1;
                            }
                            break;
                        case 4:
                            for (int i7 = 0; i7 < this.img_width; i7++) {
                                char cUnsign16 = unsign(SrcVal(i7, i2 - 1, 0));
                                char cUnsign17 = unsign(SrcVal(i7, i2 - 1, 1));
                                char cUnsign18 = unsign(SrcVal(i7, i2 - 1, 2));
                                if (i7 > 0) {
                                    cUnsign = unsign(SrcVal(i7 - 1, i2, 0));
                                    cUnsign2 = unsign(SrcVal(i7 - 1, i2, 1));
                                    cUnsign3 = unsign(SrcVal(i7 - 1, i2, 2));
                                } else {
                                    cUnsign = 0;
                                    cUnsign2 = 0;
                                    cUnsign3 = 0;
                                }
                                if (i7 > 0) {
                                    cUnsign4 = unsign(SrcVal(i7 - 1, i2 - 1, 0));
                                    cUnsign5 = unsign(SrcVal(i7 - 1, i2 - 1, 1));
                                    cUnsign6 = unsign(SrcVal(i7 - 1, i2 - 1, 2));
                                } else {
                                    cUnsign4 = 0;
                                    cUnsign5 = 0;
                                    cUnsign6 = 0;
                                }
                                int iPaethPredictor = PaethPredictor(cUnsign, cUnsign16, cUnsign4) + unsign(RawVal(i7, i2, 0));
                                int iPaethPredictor2 = PaethPredictor(cUnsign2, cUnsign17, cUnsign5) + unsign(RawVal(i7, i2, 1));
                                int iPaethPredictor3 = PaethPredictor(cUnsign3, cUnsign18, cUnsign6) + unsign(RawVal(i7, i2, 2));
                                this.pngBitmapData[si(i7, i2, 0)] = (byte) (iPaethPredictor % 256);
                                this.pngBitmapData[si(i7, i2, 1)] = (byte) (iPaethPredictor2 % 256);
                                this.pngBitmapData[si(i7, i2, 2)] = (byte) (iPaethPredictor3 % 256);
                                this.pngBitmapData[si(i7, i2, 3)] = -1;
                            }
                            break;
                    }
                }
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        } else {
            fileIO.AdvanceBytes(iReadInt);
        }
        fileIO.ReadInt();
    }

    public void destroy() {
        this.data = null;
        this.pngBitmapData = null;
        this.temp_byte_data = null;
        if (this.bitmap != null) {
        }
        this.bitmap.destroy();
    }

    public void ConvertToGreyScale(WT wt, float f) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 0; i < this.img_height; i++) {
            for (int i2 = 0; i2 < this.img_width; i2++) {
                int iUnsign = (int) ((((unsign(SrcVal(i2, i, 0)) + unsign(SrcVal(i2, i, 1))) + unsign(SrcVal(i2, i, 2))) / 3) * f);
                if (iUnsign < 0) {
                    iUnsign = 0;
                }
                if (iUnsign > 255) {
                    iUnsign = 255;
                }
                this.pngBitmapData[si(i2, i, 0)] = (byte) (iUnsign % 256);
                this.pngBitmapData[si(i2, i, 1)] = (byte) (iUnsign % 256);
                this.pngBitmapData[si(i2, i, 2)] = (byte) (iUnsign % 256);
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    public void setColorKey(int i, int i2, int i3) {
        if (this.bitmap != null) {
            this.bitmap.setColorKey(i, i2, i3);
        }
    }

    public void ReplaceHotPinkWithBlack(WT wt) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 0; i < this.img_height; i++) {
            for (int i2 = 0; i2 < this.img_width; i2++) {
                if (unsign(SrcVal(i2, i, 0)) == 255 && unsign(SrcVal(i2, i, 1)) == 0 && unsign(SrcVal(i2, i, 2)) == 255) {
                    this.pngBitmapData[si(i2, i, 0)] = 0;
                    this.pngBitmapData[si(i2, i, 1)] = 0;
                    this.pngBitmapData[si(i2, i, 2)] = 0;
                }
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    private int si(int i, int i2, int i3) {
        switch (i3) {
            case 0:
                return ((i + (i2 * this.img_width)) * 4) + 2;
            case 1:
                return ((i + (i2 * this.img_width)) * 4) + 1;
            case 2:
                return (i + (i2 * this.img_width)) * 4;
            case 3:
                return ((i + (i2 * this.img_width)) * 4) + 3;
            default:
                return 0;
        }
    }

    public boolean isLoaded(WT wt) {
        if (this.data == null) {
            return true;
        }
        if (!this.data.isLoaded() || this.data == null) {
            return false;
        }
        createBitmap(wt);
        return true;
    }

    private byte PaethPredictor(int i, int i2, int i3) {
        int i4 = ((i + i2) - i3) % 256;
        int iAbs = Math.abs(i4 - i);
        int iAbs2 = Math.abs(i4 - i2);
        int iAbs3 = Math.abs(i4 - i3);
        return (iAbs > iAbs2 || iAbs > iAbs3) ? iAbs2 <= iAbs3 ? (byte) i2 : (byte) i3 : (byte) i;
    }

    protected void finalize() {
        destroy();
    }

    public int getHeight() {
        return this.img_height;
    }

    private char unsign(byte b) {
        return b < 0 ? (char) (b + 256) : (char) b;
    }

    private void createBitmap(WT wt) {
        byte[] all = this.data.readAll();
        if (all.length == 0) {
            System.out.println(new StringBuffer().append("WTFile failed [").append(this.path).append("]").toString());
            System.out.println("------------------ ERROR DESCRIPTION ---------------------");
            switch (this.data.status()) {
                case -11:
                    System.out.println("Not Opened. The WTFile object has been created with the wt.readFile method, but the file specified has not yet been read. After calling readFile, it typically takes several seconds at least before the data is ready.");
                    break;
                case -10:
                    System.out.println("Forbidden. Not all files can be opened, especially on the local machine. Attempting to open these files will return this forbidden status.");
                    break;
                case -9:
                    System.out.println("EOF. There is nothing more to read in the file AND an attempt has been made to read beyond the end of the file.");
                    break;
                case -6:
                    System.out.println("No such file. The file that you are trying to open does not exist. Note that if you try to open a file over the internet using the normal http: methods, this error value will never be set. Instead the remote web server will return seemingly valid data, often with the form: \"Not Found. The requested URL /foobat.txt was not found on this server.\" You must always check the returned data for validity!");
                    break;
                case 0:
                    System.out.println("OK. No errors.");
                    break;
                default:
                    System.out.println(new StringBuffer().append("Unknown error : ").append(this.data.status()).toString());
                    break;
            }
            System.out.println(new StringBuffer().append("Error Number : ").append(this.data.getErrorNumber()).toString());
            System.out.println("---------------- END ERROR DESCRIPTION -------------------");
            this.data = null;
            return;
        }
        this.data = null;
        FileIO fileIO = new FileIO(this, all);
        char[] cArrReadBytes = fileIO.ReadBytes(8);
        if (cArrReadBytes[0] == 137 && cArrReadBytes[1] == 'P' && cArrReadBytes[2] == 'N' && cArrReadBytes[3] == 'G' && cArrReadBytes[4] == '\r' && cArrReadBytes[5] == '\n' && cArrReadBytes[6] == 26 && cArrReadBytes[7] == '\n') {
            this.not_iend = true;
            System.currentTimeMillis();
            while (!fileIO.Eof() && this.not_iend) {
                ReadChunk(fileIO);
            }
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
            this.bitmap.copyRectFromByteArray(this.pngBitmapData);
            this.temp_byte_data = null;
        }
    }

    public void MakeSelfOpacityMask(WT wt, float f) {
        ReplaceBlackWithHotPink(wt);
        WTBitmap wTBitmapCreateBlankBitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        wTBitmapCreateBlankBitmap.copyRect(this.bitmap);
        ReplaceHotPinkWithBlack(wt);
        ConvertToGreyScale2(wt, f);
        wTBitmapCreateBlankBitmap.enableTextureTranslucency(true);
        wTBitmapCreateBlankBitmap.setTextureOpacityMask(this.bitmap);
        wTBitmapCreateBlankBitmap.setColorKey(255, 0, 255);
        this.bitmap.destroy();
        this.bitmap = null;
        this.bitmap = wTBitmapCreateBlankBitmap;
        this.pngBitmapData = null;
    }

    public void Tint(WT wt, float f, float f2, float f3) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 1; i < this.img_height - 1; i++) {
            for (int i2 = 1; i2 < this.img_width - 1; i2++) {
                int iUnsign = (int) (unsign(SrcVal(i2, i, 0)) * f);
                int iUnsign2 = (int) (unsign(SrcVal(i2, i, 1)) * f2);
                int iUnsign3 = (int) (unsign(SrcVal(i2, i, 2)) * f3);
                if (iUnsign > 255) {
                    iUnsign = 255;
                }
                if (iUnsign2 > 255) {
                    iUnsign2 = 255;
                }
                if (iUnsign3 > 255) {
                    iUnsign3 = 255;
                }
                if (iUnsign < 0) {
                    iUnsign = 0;
                }
                if (iUnsign2 < 0) {
                    iUnsign2 = 0;
                }
                if (iUnsign3 < 0) {
                    iUnsign3 = 0;
                }
                this.pngBitmapData[si(i2, i, 0)] = (byte) (iUnsign % 256);
                this.pngBitmapData[si(i2, i, 1)] = (byte) (iUnsign2 % 256);
                this.pngBitmapData[si(i2, i, 2)] = (byte) (iUnsign3 % 256);
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }

    private boolean byteArrayMatch(char[] cArr, char[] cArr2) {
        if (cArr.length != cArr2.length) {
            return false;
        }
        for (int i = 0; i < cArr.length; i++) {
            if (cArr[i] != cArr2[i]) {
                return false;
            }
        }
        return true;
    }

    public int getWidth() {
        return this.img_width;
    }

    public byte SrcVal(int i, int i2, int i3) {
        return this.pngBitmapData[si(i, i2, i3)];
    }

    public void ReplaceBlackWithHotPink(WT wt) {
        if (this.data != null || this.pngBitmapData == null) {
            return;
        }
        for (int i = 0; i < this.img_height; i++) {
            for (int i2 = 0; i2 < this.img_width; i2++) {
                if (unsign(SrcVal(i2, i, 0)) + unsign(SrcVal(i2, i, 1)) + unsign(SrcVal(i2, i, 2)) == 0) {
                    this.pngBitmapData[si(i2, i, 0)] = -1;
                    this.pngBitmapData[si(i2, i, 1)] = 0;
                    this.pngBitmapData[si(i2, i, 2)] = -1;
                }
            }
        }
        if (this.bitmap == null) {
            this.bitmap = wt.createBlankBitmap(this.img_width, this.img_height);
        }
        this.bitmap.copyRectFromByteArray(this.pngBitmapData);
    }
}
