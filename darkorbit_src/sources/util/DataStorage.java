package util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage.class */
public class DataStorage implements Serializable {
    private byte[] data;
    private Hashtable h_keys = new Hashtable();
    private Hashtable h_values = new Hashtable();
    private boolean iced = false;

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_boolean_datavalue.class */
    private class ds_boolean_datavalue extends ds_datavalue implements Serializable {
        public boolean datavalue;
        final DataStorage this$0;

        public ds_boolean_datavalue(DataStorage dataStorage) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }

        public ds_boolean_datavalue(DataStorage dataStorage, boolean z) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
            this.datavalue = z;
            this.type = (byte) 1;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_datavalue.class */
    private abstract class ds_datavalue implements Serializable {
        public byte type;
        final DataStorage this$0;

        ds_datavalue(DataStorage dataStorage) {
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_float_datavalue.class */
    private class ds_float_datavalue extends ds_datavalue implements Serializable {
        public float datavalue;
        final DataStorage this$0;

        public ds_float_datavalue(DataStorage dataStorage) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }

        public ds_float_datavalue(DataStorage dataStorage, float f) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
            this.datavalue = f;
            this.type = (byte) 3;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_int_datavalue.class */
    private class ds_int_datavalue extends ds_datavalue implements Serializable {
        public int datavalue;
        final DataStorage this$0;

        public ds_int_datavalue(DataStorage dataStorage) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }

        public ds_int_datavalue(DataStorage dataStorage, int i) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
            this.datavalue = i;
            this.type = (byte) 2;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_object_datavalue.class */
    private class ds_object_datavalue extends ds_datavalue implements Serializable {
        public Object datavalue;
        final DataStorage this$0;

        public ds_object_datavalue(DataStorage dataStorage) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }

        public ds_object_datavalue(DataStorage dataStorage, Object obj) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
            this.datavalue = obj;
            this.type = (byte) 4;
        }
    }

    /* JADX INFO: loaded from: darkorbit.zip:darkorbit/util/DataStorage$ds_string_datavalue.class */
    private class ds_string_datavalue extends ds_datavalue implements Serializable {
        public String datavalue;
        final DataStorage this$0;

        public ds_string_datavalue(DataStorage dataStorage) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
        }

        public ds_string_datavalue(DataStorage dataStorage, String str) {
            super(dataStorage);
            this.this$0 = dataStorage;
            dataStorage.getClass();
            this.datavalue = str;
            this.type = (byte) 0;
        }
    }

    public static DataStorage build(byte[] bArr) {
        DataStorage dataStorage = new DataStorage();
        dataStorage.iced = true;
        dataStorage.data = bArr;
        if (dataStorage.Decompress()) {
            return dataStorage;
        }
        return null;
    }

    public DataStorage addKey(String str) {
        if (this.iced) {
            return null;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorage2 = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorage2 == null) {
                Hashtable hashtable = dataStorage.h_keys;
                DataStorage dataStorage3 = new DataStorage();
                dataStorage2 = dataStorage3;
                hashtable.put(strNextToken, dataStorage3);
            }
            dataStorage = dataStorage2;
        }
        return dataStorage;
    }

    public boolean getValueAsBoolean(String str, String str2) {
        if (this.iced) {
            return false;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return false;
            }
        }
        ds_datavalue ds_datavalueVar = (ds_datavalue) dataStorage.h_values.get(str2);
        if (ds_datavalueVar == null) {
            return false;
        }
        switch (ds_datavalueVar.type) {
            case 0:
                return Boolean.getBoolean(((ds_string_datavalue) ds_datavalueVar).datavalue);
            case 1:
                return ((ds_boolean_datavalue) ds_datavalueVar).datavalue;
            case 2:
                return ((ds_int_datavalue) ds_datavalueVar).datavalue != 0;
            case 3:
                return ((ds_float_datavalue) ds_datavalueVar).datavalue != 0.0f;
            case 4:
                return ((ds_object_datavalue) ds_datavalueVar).datavalue != null;
            default:
                return false;
        }
    }

    public float getValueAsFloat(String str, String str2) {
        if (this.iced) {
            return 0.0f;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return 0.0f;
            }
        }
        ds_datavalue ds_datavalueVar = (ds_datavalue) dataStorage.h_values.get(str2);
        if (ds_datavalueVar == null) {
            return 0.0f;
        }
        switch (ds_datavalueVar.type) {
            case 0:
                return Float.valueOf(((ds_string_datavalue) ds_datavalueVar).datavalue).floatValue();
            case 1:
                return ((ds_boolean_datavalue) ds_datavalueVar).datavalue ? 1.0f : 0.0f;
            case 2:
                return ((ds_int_datavalue) ds_datavalueVar).datavalue;
            case 3:
                return ((ds_float_datavalue) ds_datavalueVar).datavalue;
            case 4:
                return ((ds_object_datavalue) ds_datavalueVar).datavalue == null ? 0.0f : 1.0f;
            default:
                return 0.0f;
        }
    }

    public int Compress() {
        if (this.iced) {
            return 0;
        }
        if (this.data != null) {
            this.data = null;
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            DeflaterOutputStream deflaterOutputStream = new DeflaterOutputStream(byteArrayOutputStream);
            ObjectOutputStream objectOutputStream = new ObjectOutputStream(deflaterOutputStream);
            objectOutputStream.writeObject(this.h_keys);
            objectOutputStream.writeObject(this.h_values);
            objectOutputStream.flush();
            objectOutputStream.close();
            deflaterOutputStream.flush();
            deflaterOutputStream.close();
            byteArrayOutputStream.flush();
            byteArrayOutputStream.close();
            this.data = byteArrayOutputStream.toByteArray();
            System.out.println(new StringBuffer().append("bytes:  ").append(this.data.length).toString());
            clearkeys();
            this.iced = true;
            return this.data.length;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public boolean Decompress() {
        if (!this.iced || this.data == null) {
            return false;
        }
        try {
            ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(this.data);
            InflaterInputStream inflaterInputStream = new InflaterInputStream(byteArrayInputStream);
            ObjectInputStream objectInputStream = new ObjectInputStream(inflaterInputStream);
            this.h_keys = (Hashtable) objectInputStream.readObject();
            this.h_values = (Hashtable) objectInputStream.readObject();
            objectInputStream.close();
            inflaterInputStream.close();
            byteArrayInputStream.close();
            this.data = null;
            this.iced = false;
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public Object getValueAsObject(String str, String str2) {
        if (this.iced) {
            return null;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return null;
            }
        }
        ds_datavalue ds_datavalueVar = (ds_datavalue) dataStorage.h_values.get(str2);
        if (ds_datavalueVar == null) {
            return null;
        }
        switch (ds_datavalueVar.type) {
            case 0:
                return ((ds_string_datavalue) ds_datavalueVar).datavalue;
            case 1:
                return new Boolean(((ds_boolean_datavalue) ds_datavalueVar).datavalue);
            case 2:
                return new Integer(((ds_int_datavalue) ds_datavalueVar).datavalue);
            case 3:
                return new Float(((ds_float_datavalue) ds_datavalueVar).datavalue);
            case 4:
                return ((ds_object_datavalue) ds_datavalueVar).datavalue;
            default:
                return null;
        }
    }

    private void clearkeys() {
        clearvalues();
        if (this.h_keys != null) {
            while (this.h_keys.keys().hasMoreElements()) {
                String str = (String) this.h_keys.keys().nextElement();
                ((DataStorage) this.h_keys.get(str)).clearkeys();
                this.h_keys.remove(str);
            }
            this.h_keys.clear();
            this.h_keys = null;
        }
    }

    public byte[] getData() {
        return this.data;
    }

    public boolean addValue(String str, String str2, String str3) {
        if (this.iced) {
            return false;
        }
        ds_string_datavalue ds_string_datavalueVar = new ds_string_datavalue(this, str3);
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorageAddKey = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorageAddKey == null) {
                dataStorageAddKey = dataStorage.addKey(strNextToken);
            }
            dataStorage = dataStorageAddKey;
        }
        dataStorage.h_values.put(str2, ds_string_datavalueVar);
        return true;
    }

    public boolean isCompressed() {
        return this.iced;
    }

    public boolean addValue(String str, String str2, boolean z) {
        if (this.iced) {
            return false;
        }
        ds_boolean_datavalue ds_boolean_datavalueVar = new ds_boolean_datavalue(this, z);
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorageAddKey = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorageAddKey == null) {
                dataStorageAddKey = dataStorage.addKey(strNextToken);
            }
            dataStorage = dataStorageAddKey;
        }
        dataStorage.h_values.put(str2, ds_boolean_datavalueVar);
        return true;
    }

    public boolean addValue(String str, String str2, int i) {
        if (this.iced) {
            return false;
        }
        ds_int_datavalue ds_int_datavalueVar = new ds_int_datavalue(this, i);
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorageAddKey = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorageAddKey == null) {
                dataStorageAddKey = dataStorage.addKey(strNextToken);
            }
            dataStorage = dataStorageAddKey;
        }
        dataStorage.h_values.put(str2, ds_int_datavalueVar);
        return true;
    }

    public boolean addValue(String str, String str2, float f) {
        if (this.iced) {
            return false;
        }
        ds_float_datavalue ds_float_datavalueVar = new ds_float_datavalue(this, f);
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorageAddKey = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorageAddKey == null) {
                dataStorageAddKey = dataStorage.addKey(strNextToken);
            }
            dataStorage = dataStorageAddKey;
        }
        dataStorage.h_values.put(str2, ds_float_datavalueVar);
        return true;
    }

    public boolean addValue(String str, String str2, Object obj) {
        if (this.iced) {
            return false;
        }
        ds_object_datavalue ds_object_datavalueVar = new ds_object_datavalue(this, obj);
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            String strNextToken = stringTokenizer.nextToken();
            DataStorage dataStorageAddKey = (DataStorage) dataStorage.h_keys.get(strNextToken);
            if (dataStorageAddKey == null) {
                dataStorageAddKey = dataStorage.addKey(strNextToken);
            }
            dataStorage = dataStorageAddKey;
        }
        dataStorage.h_values.put(str2, ds_object_datavalueVar);
        return true;
    }

    public void clearAll() {
        clearkeys();
        this.h_keys = new Hashtable();
        this.h_values = new Hashtable();
        this.iced = false;
    }

    private void clearvalues() {
        if (this.h_values != null) {
            while (this.h_values.keys().hasMoreElements()) {
                String str = (String) this.h_values.keys().nextElement();
                ds_datavalue ds_datavalueVar = (ds_datavalue) this.h_values.get(str);
                switch (ds_datavalueVar.type) {
                    case 0:
                        ((ds_string_datavalue) ds_datavalueVar).datavalue = null;
                        break;
                    case 4:
                        ((ds_object_datavalue) ds_datavalueVar).datavalue = null;
                        break;
                }
                this.h_values.remove(str);
            }
            this.h_values.clear();
            this.h_values = null;
        }
    }

    public DataStorage getKey(String str) {
        if (this.iced) {
            return null;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return null;
            }
        }
        return dataStorage;
    }

    public int getValueAsInt(String str, String str2) {
        if (this.iced) {
            return 0;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return 0;
            }
        }
        ds_datavalue ds_datavalueVar = (ds_datavalue) dataStorage.h_values.get(str2);
        if (ds_datavalueVar == null) {
            return 0;
        }
        switch (ds_datavalueVar.type) {
            case 0:
                return Integer.valueOf(((ds_string_datavalue) ds_datavalueVar).datavalue).intValue();
            case 1:
                return ((ds_boolean_datavalue) ds_datavalueVar).datavalue ? 1 : 0;
            case 2:
                return ((ds_int_datavalue) ds_datavalueVar).datavalue;
            case 3:
                return (int) ((ds_float_datavalue) ds_datavalueVar).datavalue;
            case 4:
                return ((ds_object_datavalue) ds_datavalueVar).datavalue == null ? 0 : 1;
            default:
                return 0;
        }
    }

    public String getValueAsString(String str, String str2) {
        if (this.iced) {
            return null;
        }
        DataStorage dataStorage = this;
        StringTokenizer stringTokenizer = new StringTokenizer(str, "/", false);
        while (stringTokenizer.hasMoreTokens()) {
            dataStorage = (DataStorage) dataStorage.h_keys.get(stringTokenizer.nextToken());
            if (dataStorage == null) {
                return null;
            }
        }
        ds_datavalue ds_datavalueVar = (ds_datavalue) dataStorage.h_values.get(str2);
        if (ds_datavalueVar == null) {
            return null;
        }
        switch (ds_datavalueVar.type) {
            case 0:
                return ((ds_string_datavalue) ds_datavalueVar).datavalue;
            case 1:
                return String.valueOf(((ds_boolean_datavalue) ds_datavalueVar).datavalue);
            case 2:
                return String.valueOf(((ds_int_datavalue) ds_datavalueVar).datavalue);
            case 3:
                return String.valueOf(((ds_float_datavalue) ds_datavalueVar).datavalue);
            case 4:
                return ((ds_object_datavalue) ds_datavalueVar).datavalue.toString();
            default:
                return null;
        }
    }
}
