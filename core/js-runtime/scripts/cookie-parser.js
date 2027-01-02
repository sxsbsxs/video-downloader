/**
 * Advanced Netscape Cookie Parser & Formatter in JavaScript
 * Used by the runtime engine to parse browser cookie exports.
 */
class NetscapeCookieEngine {
    static parse(rawText) {
        const lines = rawText.split('\n');
        const cookies = [];
        
        for (let line of lines) {
            line = line.trim();
            if (!line || line.startsWith('#')) continue;
            
            const parts = line.split('\t');
            if (parts.length >= 7) {
                cookies.push({
                    domain: parts[0],
                    flag: parts[1],
                    path: parts[2],
                    secure: parts[3].toLowerCase() === 'true',
                    expiration: parseInt(parts[4], 10),
                    name: parts[5],
                    value: parts[6]
                });
            }
        }
        return cookies;
    }

    static serialize(cookies) {
        return cookies.map(c => `${c.name}=${c.value}`).join('; ');
    }
}

module.exports = NetscapeCookieEngine;
