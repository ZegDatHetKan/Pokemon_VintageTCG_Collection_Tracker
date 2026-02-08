#!/usr/bin/env python3
"""
download_card_images.py

Downloads the images behind DuckDuckGo external-content redirect URLs,
saving them with clean filenames.

Usage:
  python download_card_images.py
  python download_card_images.py --out images --timeout 30 --retries 4

Notes:
- These "external-content.duckduckgo.com/iu/?u=..." URLs are redirects/proxies.
  This script extracts the real "u=" target and downloads that directly.
- It also follows redirects if the target URL redirects.
"""

from __future__ import annotations

import argparse
import hashlib
import os
import re
import sys
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Optional, Tuple
from urllib.parse import urlparse, parse_qs, unquote

import requests


@dataclass(frozen=True)
class Item:
    name: str
    ddg_url: str


ITEMS: list[Item] = [
    Item(
        name="pikachu_red_cheeks_e3_variant",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2F5122b59bf6461d7a34fce34aa6476e8b349a742c17efdfb002a72293362322e9%2F1600.jpg&f=1&nofb=1&ipt=4ae036df8485be69bc25528a92e7c4240baa2a5e6d790d7319c38cb7e9bbc30c",
    ),
    Item(
        name="pikachu_poketour",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2F870a2da4a4faa706fc8266c92dae55b1518b4975c006499ffaccabec9437d055%2F240.jpg&f=1&nofb=1&ipt=64a258618839d9263a246067295664abed6080782d6c1f1aa01f0fc6da4a08e3",
    ),
    Item(
        name="pikachu_e3_yellow_cheeks",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fimages.production.sportscardinvestor.com%2F2165_4420_4622_58_E3_Yellow_Cheeks-L&f=1&nofb=1&ipt=83a20c56a99ea9c3f30ddb2728c47eb6f948708bc95bbac78ee4813345fc8256",
    ),
    Item(
        name="meowth_golden_border",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2F9cce75a9925a4f3786a84d50ae04fc5109760a21a49ed75a6145ad07fdbab526%2F1600.jpg&f=1&nofb=1&ipt=fb5331080bb7cc9b384b59dd1ef185b96cc6e66a01c82d4fbd707ab77755d3c3",
    ),
    Item(
        name="pikachu_jumbo",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Ftcgplayer-cdn.tcgplayer.com%2Fproduct%2F42402_in_1000x1000.jpg&f=1&nofb=1&ipt=20a8f17a12110679c64cd2b770c2433edf52d4a413716bed20194c0fbe09e908",
    ),
    Item(
        name="ancient_mew",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fcdn2.bulbagarden.net%2Fupload%2Fthumb%2Fd%2Fdd%2FAncientMewNintedoError.jpg%2F400px-AncientMewNintedoError.jpg&f=1&nofb=1&ipt=f90ed27c56120d1724e129baf31a30b309a1eb163e2bfe2fc2bb55ae21867de8",
    ),
    Item(
        name="legendary_birds_jumbo_moltres_articuno_zapdos",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2Fd6ivtuprfajancxa%2F1600.jpg&f=1&nofb=1&ipt=e21eb7588b6c9e9b3bf518b88ed5e5458db3d088f86a877bd73d0f1b138f8161",
    ),
    Item(
        name="rainbow_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fwww.playset.cl%2Fwp-content%2Fuploads%2F2023%2F09%2FRainbow-Energy-Holo-Promo-1.jpg&f=1&nofb=1&ipt=da9f1fae6ca4bcdc338cdeb06c1b2fa49953584ff9ef0e74d561991684e1527c",
    ),
    Item(
        name="fighting_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2Fc22d1ce64936f057f6dc878648f63e4f1fa3eb6f9bc574478964d54f96c2121a%2F240.jpg&f=1&nofb=1&ipt=7848ddccb5c9e0e8705b07b6d176d25e49d60da10ecee3482daacc4d7a6117b5",
    ),
    Item(
        name="grass_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2Fiis77iab54fbt47d%2F1600.jpg&f=1&nofb=1&ipt=51a4fd7ccec7fb29dbda2e88e9022022bb52921594d4cb7d9175b4ac83d9f737",
    ),
    Item(
        name="hoppip_japanese_back",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fcdn6966.templcdn.com%2Fwp-content%2Fuploads%2F2021%2F04%2FEN_S005Japanese-BackSpecial-Print.jpg&f=1&nofb=1&ipt=a344bea2e0e43f634d772d0a7803a321df2d850a94bb4870eb150858388f807f",
    ),
    Item(
        name="pichu_japanese_back",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fcdn6966.templcdn.com%2Fwp-content%2Fuploads%2F2021%2F04%2FEN_S006Japanese-BackSpecial-Print.jpg&f=1&nofb=1&ipt=01d8aa7114ca0321ab83ecb4adc9cb0826eaa7745de6a6833065cb5fe9a6bf53",
    ),
    Item(
        name="lightning_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fi.ebayimg.com%2Fimages%2Fg%2FAwkAAOSwKedlz95l%2Fs-l500.jpg&f=1&nofb=1&ipt=3027a688d03e3eafe66a9462d9f2a905d704e3691b6852e41af46996cee56a7b",
    ),
    Item(
        name="psychic_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fwww.sell2bbnovelties.com%2Fmm5%2Fpokemon%2FPK_P2_promo_psychic-energy-holo.jpg&f=1&nofb=1&ipt=84803eaea8b30d484eb7262218071e30e619b39ae7f9312cc55da7d1a5f09c45",
    ),
    Item(
        name="water_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fi.ebayimg.com%2Fimages%2Fg%2Fzp4AAOSwEHJmMadx%2Fs-l1600.jpg&f=1&nofb=1&ipt=01ea7289276fb74736efe1789513dd276dbd1328f76d19cfe117b5e3bb583d86",
    ),
    Item(
        name="recycle_energy",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fi.ebayimg.com%2Fimages%2Fg%2FM98AAOSw2EFmMaGP%2Fs-l400.jpg&f=1&nofb=1&ipt=69ace6e2e66a582c0d79b2a2c4d31b38391c274614a2d2a103e4448761786528",
    ),
    Item(
        name="rapidash_pokemon_center_ny",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fstorage.googleapis.com%2Fimages.pricecharting.com%2Fstc4fgdnv6srf7s6%2F1600.jpg&f=1&nofb=1&ipt=d5417197b2f8a4cc1aa12cccbfe04e4fcf608b815dd1e33ef7062680ccaeefc9",
    ),
    Item(
        name="ho_oh_pokemon_center_ny",
        ddg_url="https://external-content.duckduckgo.com/iu/?u=https%3A%2F%2Fimg.ricardostatic.ch%2Fimages%2F60941b7a-299c-4ebc-99d9-5c43d62f894e%2Ft_1000x750%2Fho-oh-wizards-black-star-promo-52-pokemon-center-new-york&f=1&nofb=1&ipt=89ca1a5b23004480abd74b4064d8fdeeed1a085fa69c2897cb4a1ba1dc4737f5",
    ),
]


def sanitize_file_
