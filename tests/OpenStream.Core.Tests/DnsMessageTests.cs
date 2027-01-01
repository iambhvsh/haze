using System.Net;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class DnsMessageTests
{
    [Fact]
    public void AsksForTheIpv4AddressesOfAName() =>
        // The example of RFC 8484, section 4.1.1.
        Assert.Equal(
            Convert.FromHexString("00000100000100000000000003777777076578616D706C6503636F6D0000010001"),
            DnsMessage.Question("www.example.com"));

    [Fact]
    public void NamesInOtherAlphabetsAreWrittenTheWayDnsKnowsThem() =>
        Assert.Contains("xn--mnchen-3ya", System.Text.Encoding.ASCII.GetString(DnsMessage.Question("münchen.de")));

    [Fact]
    public void FollowsAChainOfNamesToEveryAddress()
    {
        var answer = DnsMessage.Read(Convert.FromHexString(
            "000081800001000300000000" + "0377777707" + "6578616D706C6503636F6D0000010001" +
            "C00C" + "00050001" + "00000E10" + "0006" + "0363646EC010" + // www is another name for cdn
            "C02D" + "00010001" + "0000003C" + "0004" + "12000001" +
            "C02D" + "00010001" + "0000001E" + "0004" + "12000002"));

        Assert.Equal([IPAddress.Parse("18.0.0.1"), IPAddress.Parse("18.0.0.2")], answer.Addresses);
        Assert.Equal(TimeSpan.FromSeconds(30), answer.Lifetime);
    }

    [Theory]
    [InlineData("000081830001000000000000")] // The name does not exist.
    [InlineData("000081800001000100000000", "C00C" + "00010001" + "0000003C" + "0004" + "00000000")] // Blocked.
    public void NoAddressIsAnAnswerToo(string header, string records = "") =>
        Assert.Empty(DnsMessage.Read(Convert.FromHexString(
            header + "03777777076578616D706C6503636F6D0000010001" + records)).Addresses);

    [Theory]
    [InlineData("")]
    [InlineData("3C68746D6C3E3C626F64793E626C6F636B6564")] // A web page.
    [InlineData("000081820001000000000000")] // The server failed.
    [InlineData("000081800001000100000000037777770765")] // Cut short.
    [InlineData("00008180000000010000000000000100010000003C0004120000")] // Cut short in the address.
    public void AnythingElseIsRefused(string message) =>
        Assert.Throws<InvalidDataException>(() => DnsMessage.Read(Convert.FromHexString(message)));
}
