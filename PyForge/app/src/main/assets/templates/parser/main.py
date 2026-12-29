# Web page parser, standard library only
from html.parser import HTMLParser
from urllib.request import urlopen


class Links(HTMLParser):
    def handle_starttag(self, tag, attrs):
        href = dict(attrs).get("href")
        if tag == "a" and href:
            print(href)


with urlopen("https://www.python.org", timeout=30) as response:
    Links().feed(response.read().decode("utf-8", "replace"))
