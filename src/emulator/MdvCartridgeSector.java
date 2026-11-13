///////////////////////////////////////
// Generación de un bloque de datos estandar (cabecera + datos) de Microdrive
//
// An standard cartridge contains a maximun of 254 'sectors' of 543 bytes each:
// - A fifteen byte header-block-with-checksum
// - A 15-byte record-descriptor-with-checksum (which has a structure very much like the header block), immediately 
//   followed by the data block of 512 bytes, and a final checksum of those 512 bytes. 

//     Offset Length Name    Contents
//     ------------------------------
//       0      1   HDFLAG   Value 1, to indicate header block  *See note.
//       1      1   HDNUMB   sector number (values 254 down to 1)
//       2      2            not used (and of undetermined value)
//       4     10   HDNAME   microdrive cartridge name (blank padded)
//      14      1   HDCHK    header checksum (of first 14 bytes)

//      15      1   RECFLG   - bit 0: always 0 to indicate record block
//                           - bit 1: set for the EOF block
//                           - bit 2: reset for a PRINT file
//                           - bits 3-7: not used (value 0)
                          
//      16      1   RECNUM   data block sequence number (value starts at 0)
//      17      2   RECLEN   data block length (<=512, LSB first)
//      19     10   RECNAM   filename (blank padded)
//      29      1   DESCHK   record descriptor checksum (of previous 14 bytes)
//      30    512            data block
//     542      1   DCHK     data block checksum (of all 512 bytes of data
//                           block, even when not all bytes are used)
//     ---------
//     254 times

import java.util.Arrays;

public class MdvCartridgeSector {

    private byte[] sector = new byte[543];


    public MdvCartridgeSector(int sectorNumber, String cartridgeName) {

        //       0      1   HDFLAG   Value 1, to indicate header block  *See note.
        sector[0] = (byte) 0x01;
        //       1      1   HDNUMB   sector number (values 254 down to 1)
        sector[1] = (byte) (0xFF & sectorNumber);
        //       2      2            not used (and of undetermined value)
        sector[2] = (byte) 0x00;
        sector[3] = (byte) 0x00;
        //       4     10   HDNAME   microdrive cartridge name (blank padded)
        for (int i = 0; i < 10; i++) {
            if (i < cartridgeName.length()) {
                char caracter = cartridgeName.charAt(i);
                sector[4+i] = (byte) caracter;
            }
            else {
                sector[4+i] = (byte) 0x20;
            }
        }
        //      14      1   HDCHK    header checksum (of first 14 bytes)
        sector[14] = headerChecksum();

        //      15      1   RECFLG   - bit 0: always 0 to indicate record block
        //                           - bit 1: set for the EOF block
        //                           - bit 2: reset for a PRINT file
        //                           - bits 3-7: not used (value 0)
                                
        //      16      1   RECNUM   data block sequence number (value starts at 0)
        //      17      2   RECLEN   data block length (<=512, LSB first)
        //      19     10   RECNAM   filename (blank padded)
        //      29      1   DESCHK   record descriptor checksum (of previous 14 bytes)
        //      30    512            data block
        //     542      1   DCHK     data block checksum (of all 512 bytes of data
        //                           block, even when not all bytes are used)
        for (int i = 15; i <= 542; i++) {
            sector[i] = 0x00;
        }

    }

    private byte headerChecksum (){
        int checksum = 0;
        for (int i = 0; i < 14;  i++){
            checksum = checksum + (sector[i] & 0xFF);
            if (checksum == 255) {
                checksum = 0;
            }
            else if (checksum > 255) {
                checksum = (checksum % 256 ) + 1;
            }
        }
        return (byte) (checksum & 0xFF);
    }

    public byte[] getSector() {
        return sector;
    }

    public byte[] getHeader() {
        return Arrays.copyOf(sector, 15);
    }

    public byte[] getDataBlock() {
        return Arrays.copyOfRange(sector, 15, 543);
    }

}
