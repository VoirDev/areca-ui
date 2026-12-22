"""Loads the release scripts for their tests."""

import importlib.machinery
import importlib.util
import pathlib


def load(name):
    """A release script as a module; the scripts have no `.py` suffix."""
    path = str(pathlib.Path(__file__).resolve().parent.parent / name)
    loader = importlib.machinery.SourceFileLoader(name.replace("-", "_"), path)
    module = importlib.util.module_from_spec(importlib.util.spec_from_loader(loader.name, loader))
    loader.exec_module(module)
    return module
