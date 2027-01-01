using System.Buffers.Binary;
using System.Globalization;
using System.Net;
using System.Text;

namespace OpenStream.Core.Services;

/// <summary>What a DNS server said. No addresses means that it knows none for the name.</summary>
public sealed record DnsAnswer(IReadOnlyList<IPAddress> Addresses, TimeSpan Lifetime);

/// <summary>The one question the app asks, "which IPv4 addresses has this name", in the format of
/// RFC 1035 that DNS over HTTPS carries.</summary>
public static class DnsMessage
{
    private const ushort TypeA = 1;
    private const ushort ClassInternet = 1;
    private const int HeaderSize = 12;

    public static byte[] Question(string host)
    {
        var message = new List<byte>(HeaderSize + host.Length + 6)
        {
            0, 0, // The id stays 0, as RFC 8484 asks.
            1, 0, // A normal question that the server should follow to the end.
            0, 1, // One question, and nothing else.
            0, 0, 0, 0, 0, 0,
        };
        foreach (var label in new IdnMapping().GetAscii(host.TrimEnd('.')).Split('.'))
        {
            if (label.Length is 0 or > 63)
            {
                throw new ArgumentException("That is not a host name.", nameof(host));
            }

            message.Add((byte)label.Length);
            message.AddRange(Encoding.ASCII.GetBytes(label));
        }

        message.AddRange([0, 0, (byte)TypeA, 0, (byte)ClassInternet]);
        return [.. message];
    }

    /// <summary>Reads an answer. The addresses can follow a chain of other names, so every address
    /// in it counts.</summary>
    /// <exception cref="InvalidDataException">The server refused, or this is not an answer.</exception>
    public static DnsAnswer Read(ReadOnlySpan<byte> message)
    {
        if (message.Length < HeaderSize || (message[2] & 0x80) == 0)
        {
            throw new InvalidDataException("That is not a DNS answer.");
        }

        // 3 says that the name does not exist, which is an answer too.
        var code = message[3] & 0x0F;
        if (code is not (0 or 3))
        {
            throw new InvalidDataException($"The DNS server answered with error {code}.");
        }

        var questions = BinaryPrimitives.ReadUInt16BigEndian(message[4..]);
        var answers = BinaryPrimitives.ReadUInt16BigEndian(message[6..]);
        var position = HeaderSize;
        for (var index = 0; index < questions; index++)
        {
            position = SkipName(message, position) + 4;
        }

        var addresses = new List<IPAddress>();
        var lifetime = uint.MaxValue;
        for (var index = 0; index < answers; index++)
        {
            position = SkipName(message, position);
            var record = Slice(message, position, 10);
            var length = BinaryPrimitives.ReadUInt16BigEndian(record[8..]);
            var data = Slice(message, position + 10, length);
            position += 10 + length;
            lifetime = Math.Min(lifetime, BinaryPrimitives.ReadUInt32BigEndian(record[4..]));
            if (BinaryPrimitives.ReadUInt16BigEndian(record) == TypeA &&
                BinaryPrimitives.ReadUInt16BigEndian(record[2..]) == ClassInternet && length == 4)
            {
                var address = new IPAddress(data);
                // 0.0.0.0 is how some servers say "blocked".
                if (!address.Equals(IPAddress.Any))
                {
                    addresses.Add(address);
                }
            }
        }

        return new DnsAnswer(addresses, addresses.Count > 0 ? TimeSpan.FromSeconds(lifetime) : TimeSpan.Zero);
    }

    private static int SkipName(ReadOnlySpan<byte> message, int position)
    {
        while (true)
        {
            var length = Slice(message, position, 1)[0];
            if (length == 0)
            {
                return position + 1;
            }

            // Two high bits mean "the rest is written over there", which ends the name here.
            if ((length & 0xC0) == 0xC0)
            {
                return position + 2;
            }

            position += length + 1;
        }
    }

    private static ReadOnlySpan<byte> Slice(ReadOnlySpan<byte> message, int start, int length) =>
        start + length <= message.Length
            ? message.Slice(start, length)
            : throw new InvalidDataException("The DNS answer is cut short.");
}
