/**
 * JavaScript runtime utility for checking media stream integrity and range headers.
 */
class StreamIntegrityValidator {
    static validateRange(contentRangeHeader, expectedSize) {
        if (!contentRangeHeader) return false;
        const match = contentRangeHeader.match(/bytes\s+(\d+)-(\d+)\/(\d+|\*)/);
        if (!match) return false;
        
        const start = parseInt(match[1], 10);
        const end = parseInt(match[2], 10);
        const total = match[3] !== '*' ? parseInt(match[3], 10) : null;
        
        if (total !== null && total !== expectedSize) {
            return false;
        }
        return start <= end;
    }
}

module.exports = StreamIntegrityValidator;
